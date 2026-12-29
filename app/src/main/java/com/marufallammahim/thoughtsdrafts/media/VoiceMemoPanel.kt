package com.marufallammahim.thoughtsdrafts.media

import android.Manifest
import android.app.Activity
import android.content.Intent
import android.net.Uri
import android.provider.Settings
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Mic
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.text.font.FontWeight
import androidx.core.content.ContextCompat
import androidx.core.app.ActivityCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.marufallammahim.thoughtsdrafts.ui.theme.LocalThoughtsDraftsColors
import com.marufallammahim.thoughtsdrafts.ui.components.MotionSpecs
import java.io.File
import java.util.UUID

@Composable
fun VoiceMemoPanel(autoStart: Boolean = false, onRecordingStateChanged: (Boolean) -> Unit = {}, onSaved: (String) -> Unit = {}) {
    val context = LocalContext.current
    val colors = LocalThoughtsDraftsColors.current
    val scope = rememberCoroutineScope()
    val controller = remember(context, scope) { VoiceMemoController(AndroidVoiceRecorder(context), AndroidVoicePlayback(), scope) }
    val state by controller.state.collectAsStateWithLifecycle()
    LaunchedEffect(state.recording) { onRecordingStateChanged(state.recording) }
    val pulse = rememberInfiniteTransition(label = "memo-recording-pulse")
    val pulseAlpha by pulse.animateFloat(.35f, 1f, infiniteRepeatable(tween(700), RepeatMode.Reverse), label = "memo-pulse")
    var deliveredPath by remember { mutableStateOf<String?>(null) }
    LaunchedEffect(state.file, state.recording) {
        val completed = state.file?.takeIf { it.isFile && it.length() > 0L }
        if (!state.recording && completed != null && deliveredPath != completed.absolutePath) {
            deliveredPath = completed.absolutePath
            onSaved(completed.absolutePath)
        }
    }
    var permissionDenied by remember { mutableStateOf(false) }
    var permanentlyDenied by remember { mutableStateOf(false) }
    fun startRecording() {
        deliveredPath = null
        controller.start(File(context.filesDir, "voice-memos/" + UUID.randomUUID().toString() + ".m4a"))
    }
    val permission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        permissionDenied = !granted
        if (granted) {
            permanentlyDenied = false
            startRecording()
        } else {
            val activity = context as? Activity
            permanentlyDenied = activity != null && !ActivityCompat.shouldShowRequestPermissionRationale(activity, Manifest.permission.RECORD_AUDIO)
        }
    }
    LaunchedEffect(autoStart) {
        if (autoStart && !state.recording && state.file == null) {
            if (ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED) startRecording()
            else permission.launch(Manifest.permission.RECORD_AUDIO)
        }
    }
    DisposableEffect(controller) { onDispose { controller.release() } }
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(4.dp)) {
    Row(
        Modifier.fillMaxWidth().heightIn(min = 48.dp)
            .background(colors.surface, RoundedCornerShape(18.dp))
            .border(1.dp, colors.border, RoundedCornerShape(18.dp))
            .padding(horizontal = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(3.dp)
    ) {
        IconButton(
            onClick = {
                if (state.recording) { if (state.paused) controller.resume() else controller.pause() }
                else if (state.file != null && state.playing) controller.stopPlayback()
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
            Icon(icon, contentDescription = when {
                state.recording && state.paused -> "Resume recording"
                state.recording -> "Pause recording"
                state.playing -> "Stop playback"
                state.file != null -> "Play voice memo"
                else -> "No recording to play"
            }, tint = tint, modifier = Modifier.size(22.dp))
        }
        Row(Modifier.weight(1f).height(30.dp), horizontalArrangement = Arrangement.spacedBy(2.dp), verticalAlignment = Alignment.CenterVertically) {
            val samples = state.amplitudeSamples.takeLast(20)
            repeat(20) { index ->
                val sample = samples.getOrNull(index)?.toFloat()?.div(32767f)?.coerceIn(0f, 1f) ?: .10f
                val barHeight by animateDpAsState((4f + sample * 22f).dp, animationSpec = tween(MotionSpecs.WaveformMillis), label = "wave-bar")
                Box(Modifier.weight(1f).height(barHeight).background(if (index % 3 == 0) colors.teal.copy(alpha = .82f) else colors.mutedInk.copy(alpha = .72f), RoundedCornerShape(50)))
            }
        }
        Text("%d:%02d".format(state.elapsedMillis / 60000, (state.elapsedMillis / 1000) % 60), color = colors.ink, fontSize = 11.sp, fontWeight = FontWeight.Medium, maxLines = 1)
        if (state.recording) Box(Modifier.size(8.dp).background(androidx.compose.ui.graphics.Color.Red, CircleShape).alpha(if (!state.paused) pulseAlpha else 1f))
        IconButton(onClick = {
            if (state.recording) controller.stop()
            else if (ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED) {
                startRecording()
            } else { permissionDenied = false; permission.launch(Manifest.permission.RECORD_AUDIO) }
        }, modifier = Modifier.size(44.dp)) {
            Icon(if (state.recording) Icons.Rounded.Stop else Icons.Outlined.Mic, contentDescription = if (state.recording) "Stop recording" else "Start a new voice recording", tint = colors.ink, modifier = Modifier.size(20.dp).alpha(if (state.recording && !state.paused) pulseAlpha else 1f))
        }
    }
    if (permissionDenied) {
        Text("Microphone access is needed to record a voice memo.", color = colors.mutedInk)
        if (permanentlyDenied) {
            TextButton(onClick = {
                val intent = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:" + context.packageName))
                context.startActivity(intent)
            }, modifier = Modifier.heightIn(min = 48.dp)) { Text("Open Settings", color = colors.coral) }
        }
    }
    state.error?.let { Text(it, color = androidx.compose.material3.MaterialTheme.colorScheme.error) }
    }
}
