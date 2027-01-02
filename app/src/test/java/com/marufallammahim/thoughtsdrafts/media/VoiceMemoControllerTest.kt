package com.marufallammahim.thoughtsdrafts.media

import androidx.lifecycle.Lifecycle
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.runCurrent
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

@OptIn(ExperimentalCoroutinesApi::class)
class VoiceMemoControllerTest {
    @Test fun recordingPublishesRealRecorderAmplitudeAndStopsToFile() = runTest {
        val recorder = FakeRecorder()
        var now = 0L
        val target = File("voice-memo.m4a")
        val controller = VoiceMemoController(recorder, FakePlayback(), backgroundScope, StandardTestDispatcher(testScheduler)) { now }
        controller.start(target)
        runCurrent()
        assertTrue(controller.state.value.recording)
        assertEquals(1234, controller.state.value.amplitude)
        assertTrue(controller.state.value.amplitudeSamples.contains(1234))
        now = 1_000L
        controller.stop()
        runCurrent()
        assertEquals(target, controller.state.value.file)
        assertFalse(controller.state.value.recording)
    }

    @Test fun rotationDoesNotAutoStartAnotherRecordingAfterTheInitialRequestWasConsumed() {
        assertTrue(shouldAutoStartRecording(true, false, false, false, false, false))
        assertFalse(shouldAutoStartRecording(true, true, false, false, false, false))
        assertFalse(shouldAutoStartRecording(true, false, true, false, false, false))
        assertFalse(shouldAutoStartRecording(true, false, false, true, false, false))
        assertFalse(shouldAutoStartRecording(true, false, false, false, true, false))
        assertFalse(shouldAutoStartRecording(false, false, false, false, false, false))
    }

    @Test fun rotationOnStopFinalizesActiveRecordingForAttachment() = runTest {
        val recorder = FakeRecorder()
        var now = 0L
        val target = File("rotation-recording.m4a")
        val controller = VoiceMemoController(recorder, FakePlayback(), backgroundScope, StandardTestDispatcher(testScheduler)) { now }
        controller.start(target)
        runCurrent()
        assertTrue(controller.state.value.recording)

        // Activity recreation during rotation dispatches ON_STOP before disposal.
        now = 1_000L
        assertTrue(stopRecordingForLifecycleEvent(controller, Lifecycle.Event.ON_STOP))
        runCurrent()

        assertFalse(controller.state.value.recording)
        assertEquals(target, controller.state.value.file)
        assertEquals(1, recorder.stopCount)
        assertEquals(1, recorder.releaseCount)
        assertFalse(stopRecordingForLifecycleEvent(controller, Lifecycle.Event.ON_STOP))
    }

    @Test fun playbackStateTracksPlaybackCallbacks() = runTest {
        val playback = FakePlayback()
        var now = 0L
        val controller = VoiceMemoController(FakeRecorder(), playback, backgroundScope, StandardTestDispatcher(testScheduler)) { now }
        controller.start(File("memo.m4a"))
        runCurrent()
        now = 1_000L
        controller.stop()
        runCurrent()
        controller.play()
        assertTrue(controller.state.value.playing)
        playback.complete?.invoke()
        assertFalse(controller.state.value.playing)
    }

    @Test fun pauseResumePreservesElapsedTimeAndStopsMeterUpdates() = runTest {
        val recorder = FakeRecorder()
        var now = 1_000L
        val controller = VoiceMemoController(recorder, FakePlayback(), backgroundScope, StandardTestDispatcher(testScheduler)) { now }
        controller.start(File("paused-memo.m4a"))
        runCurrent()
        now = 4_000L
        controller.pause()
        runCurrent()
        assertTrue(controller.state.value.paused)
        assertEquals(3_000L, controller.state.value.elapsedMillis)
        now = 9_000L
        controller.resume()
        runCurrent()
        assertFalse(controller.state.value.paused)
        now = 11_000L
        controller.pause()
        runCurrent()
        assertEquals(5_000L, controller.state.value.elapsedMillis)
        assertEquals(2, recorder.pauseCount)
        assertEquals(1, recorder.resumeCount)
        controller.stop()
        runCurrent()
        assertEquals(5_000L, controller.state.value.elapsedMillis)
    }

    @Test fun rapidRepeatedStopStopsAndReleasesRecorderOnlyOnce() = runTest {
        val recorder = FakeRecorder()
        var now = 0L
        val controller = VoiceMemoController(recorder, FakePlayback(), backgroundScope, StandardTestDispatcher(testScheduler)) { now }
        controller.start(File("rapid-stop.m4a"))
        runCurrent()
        now = 1_000L
        controller.stop()
        controller.stop()
        runCurrent()
        assertEquals(1, recorder.stopCount)
        assertEquals(1, recorder.releaseCount)
        assertFalse(controller.state.value.recording)
    }

    @Test fun zeroByteRecordingIsDeletedAndNotPublished() = runTest {
        val recorder = FakeRecorder().apply { bytesToWrite = byteArrayOf() }
        var now = 0L
        val target = File("zero-byte-memo.m4a")
        val controller = VoiceMemoController(recorder, FakePlayback(), backgroundScope, StandardTestDispatcher(testScheduler)) { now }
        controller.start(target)
        runCurrent()
        now = 1_000L
        controller.stop()
        runCurrent()
        assertEquals(null, controller.state.value.file)
        assertFalse(target.exists())
        assertTrue(controller.state.value.error?.contains("no audio", true) == true)
    }

    @Test fun stopIsIdempotentAndShortRecordingSkipsRecorderStop() = runTest {
        val recorder = FakeRecorder()
        val controller = VoiceMemoController(recorder, FakePlayback(), backgroundScope, StandardTestDispatcher(testScheduler)) { 0L }
        controller.start(File("too-short-memo.m4a"))
        runCurrent()
        controller.stop()
        controller.stop()
        runCurrent()
        assertEquals(0, recorder.stopCount)
        assertEquals(1, recorder.releaseCount)
        assertFalse(controller.state.value.recording)
        assertEquals(null, controller.state.value.file)
        assertTrue(controller.state.value.error?.contains("too short", true) == true)
    }

    @Test fun stopDuringPendingPauseKeepsElapsedAudioAndFinalizesSafely() = runTest {
        val recorder = FakeRecorder()
        var now = 0L
        val controller = VoiceMemoController(recorder, FakePlayback(), backgroundScope, StandardTestDispatcher(testScheduler)) { now }
        controller.start(File("stop-during-pause.m4a"))
        runCurrent()
        now = 1_000L
        controller.pause()
        controller.stop()
        runCurrent()
        assertEquals(1_000L, controller.state.value.elapsedMillis)
        assertEquals(1, recorder.stopCount)
        assertEquals(1, recorder.releaseCount)
        assertTrue(controller.state.value.file?.isFile == true)
    }

    @Test fun amplitudeFailureDoesNotTerminateMeteringOrRecording() = runTest {
        val recorder = FakeRecorder().apply { amplitudeFailure = true }
        val controller = VoiceMemoController(recorder, FakePlayback(), backgroundScope, StandardTestDispatcher(testScheduler))
        controller.start(File("meter-error.m4a"))
        runCurrent()
        assertTrue(controller.state.value.recording)
        assertEquals(0, controller.state.value.amplitude)
        advanceTimeBy(90L)
        runCurrent()
        assertTrue(controller.state.value.recording)
        assertEquals(null, controller.state.value.error)
    }

    @Test fun focusLossAutoPausesAndDisposalFinalizesRecording() = runTest {
        val recorder = FakeRecorder()
        var now = 0L
        val controller = VoiceMemoController(recorder, FakePlayback(), backgroundScope, StandardTestDispatcher(testScheduler)) { now }
        controller.start(File("focus-loss.m4a"))
        runCurrent()
        now = 1_000L
        recorder.focusLost?.invoke()
        runCurrent()
        assertTrue(controller.state.value.paused)
        val saved = controller.finishAndRelease()
        assertTrue(saved?.isFile == true)
        assertEquals(1, recorder.stopCount)
        assertEquals(1, recorder.releaseCount)
    }

    private class FakeRecorder : VoiceRecorder {
        var file: File? = null
        var level = 1234
        var pauseCount = 0
        var resumeCount = 0
        var stopCount = 0
        var releaseCount = 0
        var bytesToWrite: ByteArray = byteArrayOf(1)
        var amplitudeFailure = false
        var focusLost: (() -> Unit)? = null
        override fun setOnAudioFocusLost(listener: () -> Unit) { focusLost = listener }
        override fun start(file: File) { this.file = file }
        override fun pause() { pauseCount++ }
        override fun resume() { resumeCount++ }
        override fun amplitude(): Int {
            if (amplitudeFailure) throw IllegalStateException("meter unavailable")
            return level
        }
        override fun stop(): File = (file ?: error("No active recording")).apply {
            stopCount++
            writeBytes(bytesToWrite)
        }
        override fun release() { releaseCount++ }
    }

    private class FakePlayback : VoicePlayback {
        var complete: (() -> Unit)? = null
        override fun play(file: File, complete: () -> Unit) { this.complete = complete }
        override fun stop() { complete = null }
    }
}
