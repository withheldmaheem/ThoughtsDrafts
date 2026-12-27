package com.marufallammahim.thoughtsdrafts.media

import android.Manifest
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
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Mic
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.text.font.FontWeight
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.marufallammahim.thoughtsdrafts.ui.theme.LocalThoughtsDraftsColors
import java.io.File
import java.util.UUID

@Composable
fun VoiceMemoPanel(onSaved: (String) -> Unit = {}) {
    val context = LocalContext.current
    val colors = LocalThoughtsDraftsColors.current
    val scope = rememberCoroutineScope()
    val controller = remember(context, scope) { VoiceMemoController(AndroidVoiceRecorder(context), AndroidVoicePlayback(), scope) }
    val state by controller.state.collectAsStateWithLifecycle()
    val pulse = rememberInfiniteTransition(label = "memo-recording-pulse")
    val pulseAlpha by pulse.animateFloat(.55f, 1f, infiniteRepeatable(tween(900), RepeatMode.Reverse), label = "memo-pulse")
    var deliveredPath by remember { mutableStateOf<String?>(null) }
    LaunchedEffect(state.file, state.recording) {
        val completed = state.file?.takeIf { it.isFile && it.length() > 0L }
        if (!state.recording && completed != null && deliveredPath != completed.absolutePath) {
            deliveredPath = completed.absolutePath
            onSaved(completed.absolutePath)
        }
    }
    var permissionDenied by remember { mutableStateOf(false) }
    val permission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        permissionDenied = !granted
        if (granted) controller.start(File(context.filesDir, "voice-memos/${UUID.randomUUID()}.m4a"))
    }
    DisposableEffect(controller) { onDispose { controller.release() } }
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(4.dp)) {
    Row(
        Modifier.fillMaxWidth().height(52.dp)
            .background(if (colors.isAmoled) colors.paper else androidx.compose.ui.graphics.Color(0xFFF2EBDA), RoundedCornerShape(4.dp))
            .padding(horizontal = 7.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(7.dp)
    ) {
        IconButton(onClick = {
            when {
                state.recording -> controller.stop()
                state.file != null && state.playing -> controller.stopPlayback()
                state.file != null -> controller.play()
            }
        }, enabled = state.recording || state.file != null, modifier = Modifier.size(48.dp)) {
            val playbackIcon = if (state.recording || state.playing) Icons.Rounded.Stop else if (state.file != null) Icons.Rounded.PlayArrow else Icons.Outlined.Mic
            Icon(playbackIcon, contentDescription = if (state.recording || state.playing) "Stop voice memo" else if (state.file != null) "Play voice memo" else "No recording to play", tint = colors.ink, modifier = Modifier.size(23.dp))
        }
        Row(Modifier.weight(1f).height(30.dp), horizontalArrangement = Arrangement.spacedBy(2.dp), verticalAlignment = Alignment.CenterVertically) {
            val samples = state.amplitudeSamples.takeLast(32)
            repeat(32) { index ->
                val sample = samples.getOrNull(index)?.toFloat()?.div(32767f)?.coerceIn(0f, 1f) ?: .12f
                val barHeight by animateDpAsState((4f + sample * 24f).dp, animationSpec = tween(90), label = "wave-bar")
                Box(Modifier.weight(1f).height(barHeight).background(
                    if (index % 3 == 0) colors.teal.copy(alpha = .82f) else colors.mutedInk.copy(alpha = .72f),
                    RoundedCornerShape(50)))
            }
        }
        IconButton(onClick = {
            if (state.recording) controller.stop()
            else if (ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED) {
                deliveredPath = null
                controller.start(File(context.filesDir, "voice-memos/${UUID.randomUUID()}.m4a"))
            } else {
                permissionDenied = false
                permission.launch(Manifest.permission.RECORD_AUDIO)
            }
        }, modifier = Modifier.size(48.dp)) {
            Icon(if (state.recording) Icons.Rounded.Stop else Icons.Outlined.Mic,
                contentDescription = if (state.recording) "Stop recording" else "Start a new voice recording",
                tint = colors.ink, modifier = Modifier.size(20.dp).alpha(if (state.recording && !state.paused) pulseAlpha else 1f))
        }
        Text("%d:%02d".format(state.elapsedMillis / 60000, (state.elapsedMillis / 1000) % 60),
            color = colors.ink, fontSize = 12.sp, fontWeight = FontWeight.Medium)
        if (state.recording) {
            IconButton(onClick = if (state.paused) controller::resume else controller::pause, modifier = Modifier.size(48.dp)) {
                Icon(if (state.paused) Icons.Rounded.PlayArrow else Icons.Rounded.Pause, contentDescription = if (state.paused) "Resume recording" else "Pause recording", tint = colors.ink)
            }
        }
    }
    if (permissionDenied) Text("Microphone permission was denied. Allow microphone access in app settings to record a memo.", color = androidx.compose.material3.MaterialTheme.colorScheme.error)
    state.error?.let { Text(it, color = androidx.compose.material3.MaterialTheme.colorScheme.error) }
    }
}
