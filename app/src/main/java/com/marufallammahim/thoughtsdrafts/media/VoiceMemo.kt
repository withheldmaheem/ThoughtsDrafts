package com.marufallammahim.thoughtsdrafts.media
import android.content.Context
import android.media.MediaPlayer
import android.media.MediaRecorder
import android.os.Build
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import java.io.File

interface VoiceRecorder { fun start(file: File); fun pause(); fun resume(); fun amplitude(): Int; fun stop(): File; fun release() }
interface VoicePlayback { fun play(file: File, complete: () -> Unit); fun stop() }
data class VoiceMemoState(val recording:Boolean=false,val paused:Boolean=false,val playing:Boolean=false,val file:File?=null,val amplitude:Int=0,val amplitudeSamples:List<Int> = emptyList(),val elapsedMillis:Long=0,val error:String?=null)

class VoiceMemoController(private val recorder:VoiceRecorder,private val playback:VoicePlayback,private val scope:CoroutineScope, private val meterDispatcher:CoroutineDispatcher=Dispatchers.IO, private val clock:()->Long={System.nanoTime()/1_000_000L}) {
 private val mutable=MutableStateFlow(VoiceMemoState())
 val state=mutable.asStateFlow()
 private var meter:Job?=null
 private var segmentStartedAt=0L
 private var accumulatedMillis=0L
 fun start(file:File) {
  if(mutable.value.recording)return
  try {
   recorder.start(file)
   segmentStartedAt=clock()
   accumulatedMillis=0L
   mutable.update{it.copy(recording=true,paused=false,playing=false,file=file,amplitude=0,amplitudeSamples=emptyList(),elapsedMillis=0,error=null)}
   meter=scope.launch(meterDispatcher){while(isActive){
    val level=recorder.amplitude().coerceIn(0,32767)
    mutable.update{current->if(!current.recording || current.paused) current else current.copy(amplitude=level,amplitudeSamples=(current.amplitudeSamples+level).takeLast(48),elapsedMillis=accumulatedMillis+(clock()-segmentStartedAt))}
    delay(100)
   }}
  } catch(e:Exception) {
   mutable.update{it.copy(recording=false,error=e.message?:"Recording failed")}
   recorder.release()
  }
 }
 fun pause() {
  val current=mutable.value
  if(!current.recording || current.paused)return
  try {
   recorder.pause()
   accumulatedMillis += (clock()-segmentStartedAt).coerceAtLeast(0L)
   mutable.update{it.copy(paused=true,elapsedMillis=accumulatedMillis,amplitude=0)}
  } catch(e:Exception) { mutable.update{it.copy(error=e.message?:"Recording could not pause")} }
 }
 fun resume() {
  val current=mutable.value
  if(!current.recording || !current.paused)return
  try {
   recorder.resume()
   segmentStartedAt=clock()
   mutable.update{it.copy(paused=false,error=null)}
  } catch(e:Exception) { mutable.update{it.copy(error=e.message?:"Recording could not resume")} }
 }
 fun stop(){
  if(!mutable.value.recording)return
  val elapsed=if(mutable.value.paused) accumulatedMillis else accumulatedMillis+(clock()-segmentStartedAt).coerceAtLeast(0L)
  mutable.update{it.copy(recording=false,paused=false,amplitude=0,elapsedMillis=elapsed)}
  meter?.cancel();meter=null
  try{val saved=recorder.stop();mutable.update{it.copy(file=saved,error=null)}}
  catch(e:Exception){mutable.update{it.copy(error=e.message?:"Recording could not stop")}}
  finally{recorder.release()}
 }
 fun play(){
  val file=mutable.value.file?:run{mutable.update{it.copy(error="Record a memo before playback")};return}
  try{playback.play(file){mutable.update{it.copy(playing=false)}};mutable.update{it.copy(playing=true,error=null)}}
  catch(e:Exception){mutable.update{it.copy(error=e.message?:"Playback failed")}}
 }
 fun stopPlayback(){try{playback.stop();mutable.update{it.copy(playing=false)}}catch(e:Exception){mutable.update{it.copy(playing=false,error=e.message?:"Playback could not stop")}}}
 fun release(){stop();meter?.cancel();meter=null;recorder.release();stopPlayback()}
}
class AndroidVoiceRecorder(private val context:Context):VoiceRecorder{
 private var recorder:MediaRecorder?=null
 private var file:File?=null
 @Suppress("DEPRECATION")
 override fun start(file:File){file.parentFile?.mkdirs();this.file=file
  val instance=if(Build.VERSION.SDK_INT>=31)MediaRecorder(context) else MediaRecorder()
  recorder=instance.apply{setAudioSource(MediaRecorder.AudioSource.MIC);setOutputFormat(MediaRecorder.OutputFormat.MPEG_4);setAudioEncoder(MediaRecorder.AudioEncoder.AAC);setAudioEncodingBitRate(96000);setAudioSamplingRate(44100);setOutputFile(file.absolutePath);prepare();start()}
 }
 override fun pause() {
  check(Build.VERSION.SDK_INT >= 26) { "Recording pause requires Android 8.0 or newer" }
  (recorder ?: error("No active recording")).pause()
 }
 override fun resume() {
  check(Build.VERSION.SDK_INT >= 26) { "Recording resume requires Android 8.0 or newer" }
  (recorder ?: error("No active recording")).resume()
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
