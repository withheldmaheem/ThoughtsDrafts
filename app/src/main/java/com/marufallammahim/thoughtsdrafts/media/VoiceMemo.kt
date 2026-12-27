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
private inline fun quietly(action: () -> Unit) { try { action() } catch (_: Exception) { } }

data class VoiceMemoState(val recording:Boolean=false,val paused:Boolean=false,val playing:Boolean=false,val file:File?=null,val amplitude:Int=0,val amplitudeSamples:List<Int> = emptyList(),val elapsedMillis:Long=0,val error:String?=null)

class VoiceMemoController(private val recorder:VoiceRecorder,private val playback:VoicePlayback,private val scope:CoroutineScope, private val meterDispatcher:CoroutineDispatcher=Dispatchers.IO, private val clock:()->Long={System.nanoTime()/1_000_000L}) {
 private val mutable=MutableStateFlow(VoiceMemoState())
 val state=mutable.asStateFlow()
 private var meter:Job?=null
 private var segmentStartedAt=0L
 private var accumulatedMillis=0L
 companion object { private const val MIN_RECORDING_DURATION_MS = 500L }
 private val recorderLock = Any()
 private var recorderActive = false
 fun start(file:File) {
  if(mutable.value.recording)return
  try {
   synchronized(recorderLock) { recorder.start(file); recorderActive = true }
   segmentStartedAt=clock()
   accumulatedMillis=0L
   mutable.update{it.copy(recording=true,paused=false,playing=false,file=file,amplitude=0,amplitudeSamples=emptyList(),elapsedMillis=0,error=null)}
   meter=scope.launch(meterDispatcher){while(isActive){
    val level=synchronized(recorderLock) { if (recorderActive && mutable.value.recording && !mutable.value.paused) recorder.amplitude().coerceIn(0,32767) else 0 }
    mutable.update{current->if(!current.recording || current.paused) current else current.copy(amplitude=level,amplitudeSamples=(current.amplitudeSamples+level).takeLast(48),elapsedMillis=accumulatedMillis+(clock()-segmentStartedAt))}
    delay(100)
   }}
  } catch(e:Exception) {
   mutable.update{it.copy(recording=false,error=e.message?:"Recording failed")}
   synchronized(recorderLock) { recorderActive = false; quietly { recorder.release() } }
   file.delete()
  }
 }
 fun pause() {
  val current=mutable.value
  if(!current.recording || current.paused)return
  try {
   synchronized(recorderLock) { if (!recorderActive) return; recorder.pause() }
   accumulatedMillis += (clock()-segmentStartedAt).coerceAtLeast(0L)
   mutable.update{it.copy(paused=true,elapsedMillis=accumulatedMillis,amplitude=0)}
  } catch(e:Exception) { mutable.update{it.copy(error=e.message?:"Recording could not pause")} }
 }
 fun resume() {
  val current=mutable.value
  if(!current.recording || !current.paused)return
  try {
   synchronized(recorderLock) { if (!recorderActive) return; recorder.resume() }
   segmentStartedAt=clock()
   mutable.update{it.copy(paused=false,error=null)}
  } catch(e:Exception) { mutable.update{it.copy(error=e.message?:"Recording could not resume")} }
 }
 fun stop(){
  if(!mutable.value.recording)return
  val elapsed=if(mutable.value.paused) accumulatedMillis else accumulatedMillis+(clock()-segmentStartedAt).coerceAtLeast(0L)
  mutable.update{it.copy(recording=false,paused=false,amplitude=0,elapsedMillis=elapsed)}
  meter?.cancel();meter=null
  synchronized(recorderLock) {
   var saved: File? = null
   var failure: String? = null
   if (recorderActive) {
    try {
     if (elapsed < MIN_RECORDING_DURATION_MS) failure = "Recording was too short to save"
     else {
      saved = recorder.stop().takeIf { it.isFile && it.length() > 0L }
      if (saved == null) failure = "Recording produced no audio"
     }
    } catch(e:Exception) {
     failure = e.message ?: "Recording could not stop"
    } finally {
     recorderActive = false
     quietly { recorder.release() }
    }
   } else failure = "Recording is no longer active"
   if (saved == null) mutable.value.file?.delete()
   mutable.update { it.copy(file=saved,error=failure) }
  }
 }
 fun play(){
  val file=mutable.value.file?:run{mutable.update{it.copy(error="Record a memo before playback")};return}
  try{playback.play(file){mutable.update{it.copy(playing=false)}};mutable.update{it.copy(playing=true,error=null)}}
  catch(e:Exception){mutable.update{it.copy(error=e.message?:"Playback failed")}}
 }
 fun stopPlayback(){try{playback.stop();mutable.update{it.copy(playing=false)}}catch(e:Exception){mutable.update{it.copy(playing=false,error=e.message?:"Playback could not stop")}}}
 fun release(){if(mutable.value.recording) stop(); synchronized(recorderLock){if(recorderActive){recorderActive=false;quietly{recorder.release()}}};meter?.cancel();meter=null;stopPlayback()}
}
class AndroidVoiceRecorder(private val context:Context):VoiceRecorder{
 private var recorder:MediaRecorder?=null
 private var file:File?=null
 @Suppress("DEPRECATION")
 override fun start(file:File){file.parentFile?.mkdirs();file.delete()
  val instance=if(Build.VERSION.SDK_INT>=31)MediaRecorder(context) else MediaRecorder()
  try { instance.apply{setAudioSource(MediaRecorder.AudioSource.MIC);setOutputFormat(MediaRecorder.OutputFormat.MPEG_4);setAudioEncoder(MediaRecorder.AudioEncoder.AAC);setAudioEncodingBitRate(96000);setAudioSamplingRate(44100);setOutputFile(file.absolutePath);prepare();start()};this.file=file;recorder=instance }
  catch(error:Exception){quietly{instance.release()};file.delete();throw error}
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
 private val lock = Any()
 private var player:MediaPlayer?=null
 override fun play(file:File,complete:()->Unit){
  require(file.isFile&&file.length()>0){"Voice memo is missing or empty"}
  stop()
  val candidate=MediaPlayer()
  try {
   synchronized(lock) {
    candidate.setDataSource(file.absolutePath)
    candidate.setOnCompletionListener { completed ->
     val shouldComplete = synchronized(lock) {
      if (player === completed) { player = null; true } else false
     }
     quietly { completed.release() }
     if (shouldComplete) complete()
    }
    candidate.prepare()
    candidate.start()
    player = candidate
   }
  } catch(error:Exception) {
   synchronized(lock) { if (player === candidate) player = null }
   quietly { candidate.release() }
   throw error
  }
 }
 override fun stop(){
  val current = synchronized(lock) { player.also { player = null } } ?: return
  quietly { if (current.isPlaying) current.stop() }
  quietly { current.release() }
}
}
