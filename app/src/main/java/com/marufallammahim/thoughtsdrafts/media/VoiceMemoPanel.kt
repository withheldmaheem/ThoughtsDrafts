package com.marufallammahim.thoughtsdrafts.media

import android.Manifest
import android.content.pm.PackageManager
import android.os.SystemClock
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Mic
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.contentDescription
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.marufallammahim.thoughtsdrafts.ui.theme.LocalThoughtsDraftsColors
import com.marufallammahim.thoughtsdrafts.diagnostics.AppDiagnostics
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.util.UUID
import kotlin.math.PI
import kotlin.math.pow
import kotlin.math.sin

internal fun shouldAutoStartRecording(
    autoStart: Boolean,
    alreadyConsumed: Boolean,
    recording: Boolean,
    starting: Boolean,
    hasSavedFile: Boolean,
    isStarting: Boolean
): Boolean = autoStart && !alreadyConsumed && !recording && !starting && !hasSavedFile && !isStarting

internal fun stopRecordingForLifecycleEvent(controller: VoiceMemoController, event: Lifecycle.Event): Boolean {
    if (event != Lifecycle.Event.ON_STOP) return false
    val current = controller.state.value
    if (!current.recording && !current.starting) return false
    controller.stop()
    return true
}

@Composable
fun VoiceMemoPanel(
    autoStart: Boolean = false,
    onRecordingStateChanged: (Boolean) -> Unit = {},
    onRequestPermission: () -> Unit = {},
    onSaved: suspend (String) -> Unit = {},
    permissionState: String = "unknown"
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val colors = LocalThoughtsDraftsColors.current
    SideEffect { AppDiagnostics.recordRecompose("VoiceMemoPanel") }
    val durableScope = remember(context) { CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate) }
    val controller = remember(context, durableScope) {
        VoiceMemoController(AndroidVoiceRecorder(context), AndroidVoicePlayback(), durableScope)
    }
    val state by controller.state.collectAsStateWithLifecycle()
    var autoStartConsumed by rememberSaveable { mutableStateOf(false) }
    DisposableEffect(controller, lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (stopRecordingForLifecycleEvent(controller, event)) {
                AppDiagnostics.recordAudioMetrics("record_stop_background", permissionState)
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }
    val latestOnSaved = rememberUpdatedState(onSaved)
    var recordingStartedAt by remember { mutableLongStateOf(0L) }
    LaunchedEffect(state.recording) {
        onRecordingStateChanged(state.recording)
        if (state.recording && recordingStartedAt == 0L) {
            recordingStartedAt = SystemClock.elapsedRealtime()
            AppDiagnostics.recordAudioMetrics("record_start", permissionState, sampleRate = state.sampleRateHz)
            AppDiagnostics.recordMemorySnapshot("audio_record_start")
        } else if (!state.recording && recordingStartedAt > 0L) {
            val fileBytes = withContext(Dispatchers.IO) { state.file?.length() }
            AppDiagnostics.recordAudioMetrics(
                "record_stop", permissionState, sampleRate = state.sampleRateHz,
                durationMs = state.elapsedMillis, fileBytes = fileBytes
            )
            AppDiagnostics.recordMemorySnapshot("audio_record_stop")
            recordingStartedAt = 0L
        }
    }

    val pulse = rememberInfiniteTransition(label = "memo-recording-pulse")
    val pulseAlpha by pulse.animateFloat(.35f, 1f, infiniteRepeatable(tween(700), RepeatMode.Reverse), label = "memo-pulse")
    var deliveredPath by remember { mutableStateOf<String?>(null) }
    var deliveryJob by remember { mutableStateOf<Job?>(null) }
    var isStarting by remember { mutableStateOf(false) }

    LaunchedEffect(state.recording, state.starting, state.error) {
        if (state.recording || state.error != null) isStarting = false
    }
    suspend fun deliverSaved(path: String) {
        if (deliveredPath == path) return
        val inFlight = deliveryJob
        if (inFlight?.isActive == true) inFlight.join()
        if (deliveredPath == path) return
        val job = durableScope.launch {
            try {
                latestOnSaved.value(path)
                deliveredPath = path
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (error: Exception) {
                AppDiagnostics.recordError("VoiceMemo", "Recorded audio could not be attached", error)
                android.widget.Toast.makeText(
                    context,
                    "Voice memo recorded but could not be attached. Audio remains saved in app storage.",
                    android.widget.Toast.LENGTH_LONG
                ).show()
            }
        }
        deliveryJob = job
        job.join()
    }

    LaunchedEffect(state.file, state.recording, state.starting, state.stopping) {
        val completed = state.file
        if (!state.recording && !state.starting && !state.stopping && completed != null) deliverSaved(completed.absolutePath)
    }

    fun startRecording() {
        if (isStarting || state.recording || state.starting || state.stopping) return
        if (ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) != PackageManager.PERMISSION_GRANTED) {
            onRequestPermission()
            return
        }
        AppDiagnostics.recordTap("Audio", "record_start")
        isStarting = true
        deliveredPath = null
        controller.start(File(context.filesDir, "voice-memos/" + UUID.randomUUID().toString() + ".m4a"))
    }

    LaunchedEffect(autoStart) {
        if (!autoStart) {
            autoStartConsumed = false
        } else if (shouldAutoStartRecording(
                autoStart, autoStartConsumed, state.recording, state.starting, state.file != null, isStarting
            ) && ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED
        ) {
            // Persist consumption across Activity recreation so rotation cannot start a second memo.
            autoStartConsumed = true
            startRecording()
        }
    }

    DisposableEffect(controller) {
        onDispose {
            durableScope.launch {
                val saved = withContext(NonCancellable) { controller.finishAndRelease() }
                if (saved != null) {
                    deliverSaved(saved.absolutePath)
                }
                durableScope.cancel()
            }
        }
    }

    val targetLevel by rememberUpdatedState(normalizeVoiceLevel(state.amplitude))
    var animatedLevel by remember { mutableFloatStateOf(.06f) }
    LaunchedEffect(state.recording, state.paused) {
        if (!state.recording || state.paused) {
            animatedLevel = .06f
            return@LaunchedEffect
        }
        while (true) {
            androidx.compose.runtime.withFrameNanos { }
            val target = targetLevel
            val factor = if (target > animatedLevel) .45f else .18f
            animatedLevel += (target - animatedLevel) * factor
        }
    }

    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Row(
            Modifier.fillMaxWidth().heightIn(min = 48.dp).padding(horizontal = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            IconButton(
                onClick = {
                    AppDiagnostics.recordTap("Audio", when {
                        state.recording && state.paused -> "resume_recording"
                        state.recording -> "pause_recording"
                        state.playing -> "stop_playback"
                        else -> "play_recording"
                    })
                    if (state.recording) {
                        if (state.paused) controller.resume() else controller.pause()
                    } else if (state.file != null && state.playing) controller.stopPlayback()
                    else if (state.file != null) controller.play()
                },
                enabled = state.recording || state.file != null,
                modifier = Modifier.size(48.dp)
            ) {
                val icon = when {
                    state.recording && !state.paused -> Icons.Rounded.Pause
                    state.recording && state.paused -> Icons.Rounded.PlayArrow
                    state.playing -> Icons.Rounded.Stop
                    else -> Icons.Rounded.PlayArrow
                }
                val tint = if (!state.recording && state.file == null) colors.mutedInk.copy(alpha = .45f) else colors.ink
                Icon(
                    icon,
                    contentDescription = when {
                        state.recording && state.paused -> "Resume recording"
                        state.recording -> "Pause recording"
                        state.playing -> "Stop playback"
                        state.file != null -> "Play voice memo"
                        else -> "No recording to play"
                    },
                    tint = tint,
                    modifier = Modifier.size(22.dp)
                )
            }

            Canvas(Modifier.weight(1f).fillMaxWidth().height(36.dp).semantics { contentDescription = "Live recording audio waveform" }) {
                val barCount = 23
                val barWidth = 3.dp.toPx()
                val slotWidth = size.width / barCount
                val centerY = size.height / 2f
                for (index in 0 until barCount) {
                    val envelope = sin(PI.toFloat() * (index + .5f) / barCount).pow(1.25f)
                    val height = (4.dp.toPx() + 26.dp.toPx() * animatedLevel * envelope)
                        .coerceIn(4.dp.toPx(), 30.dp.toPx())
                    val distance = kotlin.math.abs(index - 11)
                    val barColor = when {
                        distance <= 3 -> colors.coral
                        distance <= 7 -> lerp(colors.coral, colors.teal, (distance - 3) / 4f)
                        else -> lerp(colors.teal, colors.ink.copy(alpha = .65f), ((distance - 7) / 4f).coerceIn(0f, 1f))
                    }
                    val x = slotWidth * (index + .5f)
                    drawLine(
                        color = barColor,
                        start = Offset(x, centerY - height / 2f),
                        end = Offset(x, centerY + height / 2f),
                        strokeWidth = barWidth,
                        cap = StrokeCap.Round
                    )
                }
            }

            Text(
                "%d:%02d".format(state.elapsedMillis / 60_000, (state.elapsedMillis / 1_000) % 60),
                color = colors.ink,
                style = MaterialTheme.typography.labelSmall.copy(
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Medium,
                    fontFeatureSettings = "tnum"
                ),
                maxLines = 1
            )
            if (state.recording && !state.paused) {
                Box(Modifier.size(8.dp).background(androidx.compose.ui.graphics.Color.Red, CircleShape).alpha(pulseAlpha))
            }
            IconButton(
                onClick = {
                    if (state.recording || state.starting) {
                        AppDiagnostics.recordTap("Audio", "record_stop")
                        controller.stop()
                    } else if (ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED) startRecording()
                    else {
                        AppDiagnostics.recordTap("Audio", "request_microphone_permission")
                        onRequestPermission()
                    }
                },
                enabled = !isStarting && !state.starting && !state.stopping,
                modifier = Modifier.size(48.dp)
            ) {
                Crossfade(
                    targetState = state.recording || state.starting,
                    animationSpec = tween(130),
                    label = "memo-record-stop-morph"
                ) { recording ->
                    Icon(
                        if (recording) Icons.Rounded.Stop else Icons.Outlined.Mic,
                        contentDescription = if (recording) "Stop and save recording" else "Start a new voice recording",
                        tint = colors.ink,
                        modifier = Modifier.size(20.dp).alpha(if (state.recording && !state.paused) pulseAlpha else 1f)
                    )
                }
            }
        }
        state.error?.let { Text(it, color = MaterialTheme.colorScheme.error) }
    }
}

