package com.marufallammahim.thoughtsdrafts.media
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.runCurrent
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

@OptIn(ExperimentalCoroutinesApi::class)
class VoiceMemoControllerTest{
 @Test fun recordingPublishesRealRecorderAmplitudeAndStopsToFile()=runTest{
  val recorder=FakeRecorder();val controller=VoiceMemoController(recorder,FakePlayback(),backgroundScope,StandardTestDispatcher(testScheduler))
  controller.start(File("voice-memo.m4a"))
  assertTrue(controller.state.value.recording)
  runCurrent()
  assertEquals(1234,controller.state.value.amplitude)
  assertTrue(controller.state.value.amplitudeSamples.contains(1234))
  controller.stop()
  assertFalse(controller.state.value.recording)
  assertEquals(File("voice-memo.m4a"),controller.state.value.file)
 }
 @Test fun playbackStateTracksPlaybackCallbacks()=runTest{
  val playback=FakePlayback();val controller=VoiceMemoController(FakeRecorder(),playback,backgroundScope,StandardTestDispatcher(testScheduler))
  controller.start(File("memo.m4a"));controller.stop();controller.play()
  assertTrue(controller.state.value.playing)
  playback.complete?.invoke()
  assertFalse(controller.state.value.playing)
 }
 private class FakeRecorder:VoiceRecorder{
  var file:File?=null;var level=1234
  override fun start(file:File){this.file=file}
  override fun amplitude()=level
  override fun stop()=file?:error("No active recording")
  override fun release(){}
 }
 private class FakePlayback:VoicePlayback{
  var complete:(()->Unit)?=null
  override fun play(file:File,complete:()->Unit){this.complete=complete}
  override fun stop(){complete=null}
 }
}
