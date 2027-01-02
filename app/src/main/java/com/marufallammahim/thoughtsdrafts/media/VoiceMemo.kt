package com.marufallammahim.thoughtsdrafts.media

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFocusRequest
import android.media.AudioManager
import android.media.MediaPlayer
import android.media.MediaRecorder
import android.os.Build
import android.os.SystemClock
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import java.io.File
import java.io.IOException
import com.marufallammahim.thoughtsdrafts.diagnostics.AppDiagnostics

interface VoiceRecorder {
    fun start(file: File)
    fun pause()
    fun resume()
    fun amplitude(): Int
    fun stop(): File
    fun release()
    fun sampleRateHz(): Int = 0
    fun setOnAudioFocusLost(listener: () -> Unit) {}
}

interface VoicePlayback {
    fun play(file: File, complete: () -> Unit)
    fun stop()
}

private inline fun quietlyLogged(source: String, action: () -> Unit) {
    try { action() } catch (error: Exception) { AppDiagnostics.recordError(source, "Voice cleanup operation failed", error) }
}

private inline fun quietly(action: () -> Unit) = quietlyLogged("VoiceMemo", action)

data class VoiceMemoState(
    val recording: Boolean = false,
    val paused: Boolean = false,
    val playing: Boolean = false,
    val file: File? = null,
    val amplitude: Int = 0,
    val amplitudeSamples: List<Int> = emptyList(),
    val elapsedMillis: Long = 0,
    val sampleRateHz: Int = 0,
    val error: String? = null,
    val starting: Boolean = false,
    val stopping: Boolean = false
)

private enum class RecorderLifecycle { IDLE, PREPARING, RECORDING, PAUSED, STOPPING, RELEASED }

class VoiceMemoController(
    private val recorder: VoiceRecorder,
    private val playback: VoicePlayback,
    private val scope: CoroutineScope,
    private val meterDispatcher: CoroutineDispatcher = Dispatchers.IO,
    private val clock: () -> Long = { System.nanoTime() / 1_000_000L }
) {
    private val mutable = MutableStateFlow(VoiceMemoState())
    val state = mutable.asStateFlow()
    private val recorderLock = Any()
    private var lifecycle = RecorderLifecycle.IDLE
    private var recorderActive = false
    private var meter: Job? = null
    private var startJob: Job? = null
    private var stopJob: Job? = null
    private var segmentStartedAt = 0L
    private var accumulatedMillis = 0L

    companion object {
        private const val MIN_RECORDING_DURATION_MS = 500L
        private const val METER_INTERVAL_MS = 45L
    }

    init {
        recorder.setOnAudioFocusLost { pause() }
    }

    fun start(file: File) {
        val accepted = synchronized(recorderLock) {
            if (lifecycle == RecorderLifecycle.PREPARING ||
                lifecycle == RecorderLifecycle.RECORDING ||
                lifecycle == RecorderLifecycle.PAUSED ||
                lifecycle == RecorderLifecycle.STOPPING
            ) false else {
                lifecycle = RecorderLifecycle.PREPARING
                mutable.update { it.copy(starting = true, stopping = false, error = null) }
                true
            }
        }
        if (!accepted) return

        startJob = scope.launch {
            val failure = withContext(meterDispatcher) {
                synchronized(recorderLock) {
                    try {
                        recorder.start(file)
                        recorderActive = true
                        lifecycle = RecorderLifecycle.RECORDING
                        null
                    } catch (error: Exception) {
                        lifecycle = RecorderLifecycle.RELEASED
                        recorderActive = false
                        quietlyLogged("VoiceMemo", recorder::release)
                        error
                    }
                }
            }
            if (failure != null) {
                file.delete()
                mutable.update {
                    it.copy(
                        recording = false, paused = false, starting = false,
                        stopping = false, file = null,
                        error = failure.message ?: "Recording could not start. Check microphone access and available storage."
                    )
                }
                return@launch
            }
            segmentStartedAt = clock()
            accumulatedMillis = 0L
            mutable.update {
                it.copy(
                    recording = true, paused = false, starting = false,
                    stopping = false, playing = false, file = file,
                    amplitude = 0, amplitudeSamples = emptyList(),
                    elapsedMillis = 0L, sampleRateHz = recorder.sampleRateHz(), error = null
                )
            }
            startMetering()
        }
    }

    private fun startMetering() {
        meter?.cancel()
        meter = scope.launch(meterDispatcher) {
            while (isActive) {
                val level = synchronized(recorderLock) {
                    if (lifecycle == RecorderLifecycle.RECORDING && recorderActive) {
                        try { recorder.amplitude().coerceIn(0, 32_767) }
                        catch (error: Exception) { AppDiagnostics.recordError("VoiceMemo", "Amplitude sampling failed", error); 0 }
                    } else 0
                }
                mutable.update { current ->
                    if (!current.recording || current.paused) current
                    else current.copy(
                        amplitude = level,
                        amplitudeSamples = (current.amplitudeSamples + level).takeLast(48),
                        elapsedMillis = accumulatedMillis + (clock() - segmentStartedAt).coerceAtLeast(0L)
                    )
                }
                delay(METER_INTERVAL_MS)
            }
        }
    }

    fun pause() {
        var pausedSegmentDuration = 0L
        val accepted = synchronized(recorderLock) {
            if (lifecycle != RecorderLifecycle.RECORDING || !recorderActive) false
            else {
                pausedSegmentDuration = (clock() - segmentStartedAt).coerceAtLeast(0L)
                accumulatedMillis += pausedSegmentDuration
                lifecycle = RecorderLifecycle.PAUSED
                true
            }
        }
        if (!accepted) return
        meter?.cancel()
        scope.launch {
            val outcome = withContext(meterDispatcher) {
                synchronized(recorderLock) {
                    if (lifecycle != RecorderLifecycle.PAUSED) null
                    else try { recorder.pause(); true }
                    catch (error: Exception) {
                        AppDiagnostics.recordError("VoiceMemo", "Recorder pause failed", error)
                        if (lifecycle == RecorderLifecycle.PAUSED) {
                            lifecycle = RecorderLifecycle.RECORDING
                            accumulatedMillis = (accumulatedMillis - pausedSegmentDuration).coerceAtLeast(0L)
                            false
                        } else null
                    }
                }
            }
            when (outcome) {
                null -> Unit
                true -> mutable.update { it.copy(paused = true, amplitude = 0, elapsedMillis = accumulatedMillis) }
                false -> {
                    mutable.update { it.copy(paused = false, error = "Recording could not pause") }
                    startMetering()
                }
            }
        }
    }

    fun resume() {
        val accepted = synchronized(recorderLock) {
            if (lifecycle != RecorderLifecycle.PAUSED || !recorderActive) false
            else { lifecycle = RecorderLifecycle.RECORDING; true }
        }
        if (!accepted) return
        scope.launch {
            val outcome = withContext(meterDispatcher) {
                synchronized(recorderLock) {
                    if (lifecycle != RecorderLifecycle.RECORDING) null
                    else try { recorder.resume(); true }
                    catch (error: Exception) { AppDiagnostics.recordError("VoiceMemo", "Recorder resume failed", error); lifecycle = RecorderLifecycle.PAUSED; false }
                }
            }
            when (outcome) {
                null -> Unit
                true -> {
                    segmentStartedAt = clock()
                    mutable.update { it.copy(paused = false, error = null) }
                    startMetering()
                }
                false -> mutable.update { it.copy(paused = true, error = "Recording could not resume") }
            }
        }
    }

    fun stop() {
        var wasPaused = false
        val accepted = synchronized(recorderLock) {
            if (lifecycle != RecorderLifecycle.RECORDING && lifecycle != RecorderLifecycle.PAUSED) false
            else {
                wasPaused = lifecycle == RecorderLifecycle.PAUSED
                lifecycle = RecorderLifecycle.STOPPING
                true
            }
        }
        if (!accepted) return
        val elapsed = if (wasPaused) accumulatedMillis
        else accumulatedMillis + (clock() - segmentStartedAt).coerceAtLeast(0L)
        meter?.cancel()
        mutable.update { it.copy(recording = false, paused = false, stopping = true, amplitude = 0, elapsedMillis = elapsed) }
        stopJob = scope.launch { finalizeStop(elapsed) }
    }

    private suspend fun finalizeStop(elapsed: Long): File? {
        val result = withContext(meterDispatcher) {
            synchronized(recorderLock) {
                var saved: File? = null
                var failure: String? = null
                try {
                    if (recorderActive) {
                        if (elapsed < MIN_RECORDING_DURATION_MS) {
                            failure = "Recording was too short to save"
                        } else {
                            saved = recorder.stop().takeIf { it.isFile && it.length() > 0L }
                            if (saved == null) failure = "Recording produced no audio"
                        }
                    } else {
                        failure = "Recording is no longer active"
                    }
                } catch (error: Exception) {
                    failure = error.message ?: "Recording could not stop"
                } finally {
                    recorderActive = false
                    quietly { recorder.release() }
                    lifecycle = RecorderLifecycle.RELEASED
                }
                if (saved == null) mutable.value.file?.delete()
                saved to failure
            }
        }
        mutable.update {
            it.copy(file = result.first, error = result.second, stopping = false, starting = false, recording = false, paused = false)
        }
        return result.first
    }

    /** Finalizes active audio even when the composable is leaving the composition. */
    suspend fun finishAndRelease(): File? {
        startJob?.join()
        meter?.cancelAndJoin()
        stopJob?.join()
        val currentLifecycle = synchronized(recorderLock) { lifecycle }
        if (currentLifecycle == RecorderLifecycle.RECORDING || currentLifecycle == RecorderLifecycle.PAUSED) {
            val wasPaused = currentLifecycle == RecorderLifecycle.PAUSED
            val elapsed = if (wasPaused) accumulatedMillis
            else accumulatedMillis + (clock() - segmentStartedAt).coerceAtLeast(0L)
            synchronized(recorderLock) { lifecycle = RecorderLifecycle.STOPPING }
            mutable.update { it.copy(recording = false, paused = false, stopping = true, amplitude = 0, elapsedMillis = elapsed) }
            return finalizeStop(elapsed)
        }
        withContext(meterDispatcher) {
            synchronized(recorderLock) {
                if (recorderActive) {
                    recorderActive = false
                    quietly { recorder.release() }
                }
                lifecycle = RecorderLifecycle.RELEASED
            }
        }
        stopPlayback()
        return mutable.value.file
    }

    fun play() {
        val file = mutable.value.file ?: run {
            mutable.update { it.copy(error = "Record a memo before playback") }
            return
        }
        try {
            playback.play(file) { mutable.update { it.copy(playing = false) } }
            mutable.update { it.copy(playing = true, error = null) }
        } catch (error: Exception) {
            mutable.update { it.copy(playing = false, error = error.message ?: "Playback failed") }
        }
    }

    fun stopPlayback() {
        try {
            playback.stop()
            mutable.update { it.copy(playing = false) }
        } catch (error: Exception) {
            mutable.update { it.copy(playing = false, error = error.message ?: "Playback could not stop") }
        }
    }

    fun release() {
        scope.launch { finishAndRelease() }
    }
}

class AndroidVoiceRecorder(private val context: Context) : VoiceRecorder {
    private var recorder: MediaRecorder? = null
    private var activeSampleRate = 0
    private var file: File? = null
    private var audioFocusRequest: AudioFocusRequest? = null
    private var onAudioFocusLost: () -> Unit = {}
    private val audioManager = context.getSystemService(Context.AUDIO_SERVICE) as AudioManager
    private val focusListener = AudioManager.OnAudioFocusChangeListener { change ->
        if (change == AudioManager.AUDIOFOCUS_LOSS ||
            change == AudioManager.AUDIOFOCUS_LOSS_TRANSIENT ||
            change == AudioManager.AUDIOFOCUS_LOSS_TRANSIENT_CAN_DUCK
        ) onAudioFocusLost()
    }

    override fun setOnAudioFocusLost(listener: () -> Unit) {
        onAudioFocusLost = listener
    }

    private fun requestFocus() {
        val request = AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN_TRANSIENT_EXCLUSIVE)
            .setAudioAttributes(
                AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_MEDIA)
                    .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                    .build()
            )
            .setOnAudioFocusChangeListener(focusListener)
            .setAcceptsDelayedFocusGain(false)
            .build()
        audioFocusRequest = request
        check(audioManager.requestAudioFocus(request) == AudioManager.AUDIOFOCUS_REQUEST_GRANTED) {
            "Microphone is unavailable because another app is using audio focus"
        }
    }

    private fun abandonFocus() {
        audioFocusRequest?.let { request -> quietly { audioManager.abandonAudioFocusRequest(request) } }
        audioFocusRequest = null
    }

    @Suppress("DEPRECATION")
    private fun newRecorder(): MediaRecorder =
        if (Build.VERSION.SDK_INT >= 31) MediaRecorder(context) else MediaRecorder()

    override fun start(file: File) {
        val parent = file.parentFile ?: throw IOException("Voice memo storage directory is unavailable")
        if (!parent.exists() && !parent.mkdirs()) throw IOException("Could not create voice memo storage directory")
        if (!parent.isDirectory || !parent.canWrite()) throw IOException("Voice memo storage is not writable")
        file.delete()
        requestFocus()
        val formats = listOf(44_100 to 96_000, 16_000 to 64_000)
        var lastError: Exception? = null
        for ((sampleRate, bitRate) in formats) {
            val candidate = newRecorder()
            try {
                candidate.setAudioSource(MediaRecorder.AudioSource.MIC)
                candidate.setOutputFormat(MediaRecorder.OutputFormat.MPEG_4)
                candidate.setAudioEncoder(MediaRecorder.AudioEncoder.AAC)
                candidate.setAudioSamplingRate(sampleRate)
                candidate.setAudioEncodingBitRate(bitRate)
                candidate.setOutputFile(file.absolutePath)
                candidate.prepare()
                candidate.start()
                recorder = candidate
                activeSampleRate = sampleRate
                this.file = file
                return
            } catch (error: Exception) {
                lastError = error
                quietlyLogged("VoiceMemo") { candidate.reset() }
                quietlyLogged("VoiceMemo") { candidate.release() }
                file.delete()
            }
        }
        abandonFocus()
        throw IllegalStateException(
            "Recording could not start on this device. Check microphone access and try again.",
            lastError
        )
    }

    override fun pause() {
        check(Build.VERSION.SDK_INT >= 26) { "Recording pause requires Android 8.0 or newer" }
        (recorder ?: error("No active recording")).pause()
        abandonFocus()
    }

    override fun resume() {
        check(Build.VERSION.SDK_INT >= 26) { "Recording resume requires Android 8.0 or newer" }
        requestFocus()
        try {
            (recorder ?: error("No active recording")).resume()
        } catch (error: Exception) {
            abandonFocus()
            throw error
        }
    }

    override fun amplitude(): Int = recorder?.maxAmplitude ?: 0

    override fun sampleRateHz(): Int = activeSampleRate

    override fun stop(): File {
        val active = recorder ?: error("No active recording")
        active.stop()
        return file?.takeIf { it.isFile && it.length() > 0L } ?: error("Recording produced no audio")
    }

    override fun release() {
        recorder?.let { active ->
            quietlyLogged("VoiceMemo") { active.reset() }
            quietlyLogged("VoiceMemo") { active.release() }
        }
        recorder = null
        activeSampleRate = 0
        file = null
        abandonFocus()
    }
}

class AndroidVoicePlayback : VoicePlayback {
    private val lock = Any()
    private var player: MediaPlayer? = null

    override fun play(file: File, complete: () -> Unit) {
        stop()
        val candidate = MediaPlayer()
        try {
            synchronized(lock) {
                candidate.setDataSource(file.absolutePath)
                candidate.setOnCompletionListener { completed ->
                    val shouldComplete = synchronized(lock) {
                        if (player === completed) { player = null; true } else false
                    }
                    quietlyLogged("VoiceMemo") { completed.release() }
                    if (shouldComplete) complete()
                }
                player = candidate
                val prepareStartedAt = SystemClock.elapsedRealtimeNanos()
                candidate.setOnPreparedListener { prepared ->
                    val prepareLatencyMs = (SystemClock.elapsedRealtimeNanos() - prepareStartedAt).coerceAtLeast(0L) / 1_000_000L
                    AppDiagnostics.recordAudioMetrics("playback_prepared", "not_required", prepareLatencyMs = prepareLatencyMs)
                    var startFailed = false
                    synchronized(lock) {
                        if (player === prepared) {
                            try {
                                prepared.start()
                            } catch (error: Exception) {
                                player = null
                                startFailed = true
                                AppDiagnostics.recordError("VoiceMemo", "Prepared audio could not start", error)
                                quietlyLogged("VoiceMemo") { prepared.release() }
                            }
                        } else {
                            quietlyLogged("VoiceMemo") { prepared.release() }
                        }
                    }
                    if (startFailed) complete()
                }
                candidate.setOnErrorListener { failed, what, extra ->
                    val shouldComplete = synchronized(lock) {
                        if (player === failed) { player = null; true } else false
                    }
                    AppDiagnostics.recordError(
                        "VoiceMemo",
                        "Audio preparation/playback failed (what=$what, extra=$extra)"
                    )
                    quietlyLogged("VoiceMemo") { failed.release() }
                    if (shouldComplete) complete()
                    true
                }
                candidate.prepareAsync()
            }
        } catch (error: Exception) {
            synchronized(lock) { if (player === candidate) player = null }
            quietlyLogged("VoiceMemo") { candidate.release() }
            AppDiagnostics.recordError("VoiceMemo", "Playback setup failed", error)
            throw error
        }
    }

    override fun stop() {
        val current = synchronized(lock) { player.also { player = null } } ?: return
        quietlyLogged("VoiceMemo") { if (current.isPlaying) current.stop() }
        quietlyLogged("VoiceMemo") { current.release() }
    }
}
