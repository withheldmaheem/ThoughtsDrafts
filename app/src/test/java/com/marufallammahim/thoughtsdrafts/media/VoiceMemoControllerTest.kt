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
  val recorder=FakeRecorder();var now=0L
  val controller=VoiceMemoController(recorder,FakePlayback(),backgroundScope,StandardTestDispatcher(testScheduler)){now}
  controller.start(File("voice-memo.m4a"))
  assertTrue(controller.state.value.recording)
  runCurrent()
  assertEquals(1234,controller.state.value.amplitude)
  assertTrue(controller.state.value.amplitudeSamples.contains(1234))
  now=1_000L
  controller.stop()
  assertFalse(controller.state.value.recording)
  assertEquals(File("voice-memo.m4a"),controller.state.value.file)
 }
 @Test fun playbackStateTracksPlaybackCallbacks()=runTest{
  val playback=FakePlayback();var now=0L
  val controller=VoiceMemoController(FakeRecorder(),playback,backgroundScope,StandardTestDispatcher(testScheduler)){now}
  controller.start(File("memo.m4a"));now=1_000L;controller.stop();controller.play()
  assertTrue(controller.state.value.playing)
  playback.complete?.invoke()
  assertFalse(controller.state.value.playing)
 }
 @Test fun pauseResumePreservesElapsedTimeAndStopsMeterUpdates()=runTest{
  val recorder=FakeRecorder();var now=1_000L
  val controller=VoiceMemoController(recorder,FakePlayback(),backgroundScope,StandardTestDispatcher(testScheduler)){now}
  controller.start(File("paused-memo.m4a"));now=4_000L;controller.pause()
  assertTrue(controller.state.value.paused);assertEquals(3_000L,controller.state.value.elapsedMillis)
  now=9_000L;controller.resume();assertFalse(controller.state.value.paused)
  now=11_000L;controller.pause();assertEquals(5_000L,controller.state.value.elapsedMillis)
  assertEquals(2,recorder.pauseCount);assertEquals(1,recorder.resumeCount)
  controller.stop();assertEquals(5_000L,controller.state.value.elapsedMillis)
 }

 @Test fun rapidRepeatedStopStopsAndReleasesRecorderOnlyOnce()=runTest{
  val recorder=FakeRecorder();var now=0L
  val controller=VoiceMemoController(recorder,FakePlayback(),backgroundScope,StandardTestDispatcher(testScheduler)){now}
  controller.start(File("rapid-stop.m4a"));now=1_000L
  controller.stop();controller.stop()
  assertEquals(1,recorder.stopCount)
  assertEquals(1,recorder.releaseCount)
  assertFalse(controller.state.value.recording)
 }
 @Test fun zeroByteRecordingIsDeletedAndNotPublished()=runTest{
  val recorder=FakeRecorder().apply { bytesToWrite = byteArrayOf() };var now=0L
  val target=File("zero-byte-memo.m4a")
  val controller=VoiceMemoController(recorder,FakePlayback(),backgroundScope,StandardTestDispatcher(testScheduler)){now}
  controller.start(target);now=1_000L;controller.stop()
  assertEquals(null,controller.state.value.file)
  assertFalse(target.exists())
  assertTrue(controller.state.value.error?.contains("no audio",true)==true)
 }
 @Test fun stopIsIdempotentAndShortRecordingSkipsRecorderStop()=runTest{
  val recorder=FakeRecorder();var now=0L
  val controller=VoiceMemoController(recorder,FakePlayback(),backgroundScope,StandardTestDispatcher(testScheduler)){now}
  controller.start(File("too-short-memo.m4a"))
  controller.stop()
  controller.stop()
  assertEquals(0,recorder.stopCount)
  assertEquals(1,recorder.releaseCount)
  assertFalse(controller.state.value.recording)
  assertEquals(null,controller.state.value.file)
 }
 private class FakeRecorder:VoiceRecorder{
  var file:File?=null;var level=1234;var pauseCount=0;var resumeCount=0
  override fun start(file:File){this.file=file}
  override fun pause(){pauseCount++}
  override fun resume(){resumeCount++}
  override fun amplitude()=level
  var stopCount=0;var releaseCount=0
  var bytesToWrite: ByteArray = byteArrayOf(1)
  override fun stop()=(file?:error("No active recording")).apply { stopCount++;writeBytes(bytesToWrite) }
  override fun release(){releaseCount++}
 }
 private class FakePlayback:VoicePlayback{
  var complete:(()->Unit)?=null
  override fun play(file:File,complete:()->Unit){this.complete=complete}
  override fun stop(){complete=null}
 }
}
