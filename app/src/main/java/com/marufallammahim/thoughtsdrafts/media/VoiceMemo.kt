package com.marufallammahim.thoughtsdrafts.media
import android.content.Context
import android.media.MediaPlayer
import android.media.MediaRecorder
import android.os.Build
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.io.File

interface VoiceRecorder { fun start(file: File); fun amplitude(): Int; fun stop(): File; fun release() }
interface VoicePlayback { fun play(file: File, complete: () -> Unit); fun stop() }
data class VoiceMemoState(val recording:Boolean=false,val playing:Boolean=false,val file:File?=null,val amplitude:Int=0,val amplitudeSamples:List<Int> = emptyList(),val elapsedMillis:Long=0,val error:String?=null)

class VoiceMemoController(private val recorder:VoiceRecorder,private val playback:VoicePlayback,private val scope:CoroutineScope, private val meterDispatcher:CoroutineDispatcher=Dispatchers.IO) {
 private val mutable=MutableStateFlow(VoiceMemoState())
 val state=mutable.asStateFlow()
 private var meter:Job?=null
 private var started=0L
 fun start(file:File) {
  if(mutable.value.recording)return
  try { recorder.start(file);started=System.currentTimeMillis();mutable.value=VoiceMemoState(recording=true,file=file)
   meter=scope.launch(meterDispatcher){while(isActive){val level=recorder.amplitude().coerceIn(0,32767)
     mutable.value=mutable.value.copy(amplitude=level,amplitudeSamples=(mutable.value.amplitudeSamples+level).takeLast(48),elapsedMillis=System.currentTimeMillis()-started);delay(100)}}
  } catch(e:Exception){mutable.value=mutable.value.copy(error=e.message?:"Recording failed");recorder.release()}
 }
 fun stop(){meter?.cancel();meter=null;try{mutable.value=mutable.value.copy(recording=false,amplitude=0,file=recorder.stop())}catch(e:Exception){mutable.value=mutable.value.copy(recording=false,error=e.message?:"Recording could not stop")}finally{recorder.release()}}
 fun play(){val file=mutable.value.file?:run{mutable.value=mutable.value.copy(error="Record a memo before playback");return};try{playback.play(file){mutable.value=mutable.value.copy(playing=false)};mutable.value=mutable.value.copy(playing=true,error=null)}catch(e:Exception){mutable.value=mutable.value.copy(error=e.message?:"Playback failed")}}
 fun stopPlayback(){try{playback.stop();mutable.value=mutable.value.copy(playing=false)}catch(e:Exception){mutable.value=mutable.value.copy(playing=false,error=e.message?:"Playback could not stop")}}
 fun release(){meter?.cancel();recorder.release();playback.stop()}
}
class AndroidVoiceRecorder(private val context:Context):VoiceRecorder{
 private var recorder:MediaRecorder?=null
 private var file:File?=null
 @Suppress("DEPRECATION")
 override fun start(file:File){file.parentFile?.mkdirs();this.file=file
  val instance=if(Build.VERSION.SDK_INT>=31)MediaRecorder(context) else MediaRecorder()
  recorder=instance.apply{setAudioSource(MediaRecorder.AudioSource.MIC);setOutputFormat(MediaRecorder.OutputFormat.MPEG_4);setAudioEncoder(MediaRecorder.AudioEncoder.AAC);setAudioEncodingBitRate(96000);setAudioSamplingRate(44100);setOutputFile(file.absolutePath);prepare();start()}
 }
 override fun amplitude()=recorder?.maxAmplitude?:0
 override fun stop():File{val active=recorder?:error("No active recording");active.stop();return file?.takeIf{it.isFile&&it.length()>0}?:error("Recording produced no audio")}
 override fun release(){recorder?.release();recorder=null;file=null}
}
class AndroidVoicePlayback:VoicePlayback{
 private var player:MediaPlayer?=null
 override fun play(file:File,complete:()->Unit){require(file.isFile&&file.length()>0){"Voice memo is missing or empty"};stop();player=MediaPlayer().apply{setDataSource(file.absolutePath);setOnCompletionListener{complete();release();player=null};prepare();start()}}
 override fun stop(){player?.let{p->try{if(p.isPlaying)p.stop()}finally{p.release();player=null}}}
}
