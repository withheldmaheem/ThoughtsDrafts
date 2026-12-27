package com.marufallammahim.thoughtsdrafts.media
import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Button
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.marufallammahim.thoughtsdrafts.ui.theme.LocalThoughtsDraftsColors
import java.io.File
import java.util.UUID

@Composable
fun VoiceMemoPanel(onSaved: (String) -> Unit = {}){
 val context= LocalContext.current
 val colors = LocalThoughtsDraftsColors.current
 val scope= rememberCoroutineScope()
 val controller= remember(context,scope){VoiceMemoController(AndroidVoiceRecorder(context),AndroidVoicePlayback(),scope)}
 val state by controller.state.collectAsStateWithLifecycle()
 val pulseTransition = rememberInfiniteTransition(label = "recording-pulse")
 val recordingAlpha by pulseTransition.animateFloat(initialValue = 0.58f, targetValue = 1f, animationSpec = infiniteRepeatable(animation = tween(900), repeatMode = RepeatMode.Reverse), label = "recording-alpha")
 var deliveredPath by remember { mutableStateOf<String?>(null) }
 LaunchedEffect(state.file, state.recording) {
  val completed = state.file?.takeIf { it.isFile && it.length() > 0L }
  if (!state.recording && completed != null && deliveredPath != completed.absolutePath) {
   deliveredPath = completed.absolutePath
   onSaved(completed.absolutePath)
  }
 }
 var permissionDenied by remember { mutableStateOf(false) }
 val permission=rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()){granted->
  permissionDenied = !granted
  if(granted)controller.start(File(context.filesDir,"voice-memos/${UUID.randomUUID()}.m4a"))
 }
 DisposableEffect(controller){onDispose{controller.release()}}
 Column(verticalArrangement=Arrangement.spacedBy(5.dp)){
  Text("Voice memo (.m4a)")
  Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(6.dp)){
   if(state.recording) {
    Button(onClick=if(state.paused) controller::resume else controller::pause) { Text(if(state.paused) "Resume" else "Pause") }
    Button(onClick=controller::stop){Text("Stop recording")}
   } else Button(onClick={
    if(ContextCompat.checkSelfPermission(context,Manifest.permission.RECORD_AUDIO)==PackageManager.PERMISSION_GRANTED)
     controller.start(File(context.filesDir,"voice-memos/${UUID.randomUUID()}.m4a"))
    else { permissionDenied = false; permission.launch(Manifest.permission.RECORD_AUDIO) }
   }){Text("Record")}
   if(state.file!=null)Button(onClick=if(state.playing)controller::stopPlayback else controller::play){Text(if(state.playing)"Stop playback" else "Play")}
  }
  if(state.recording){
   Text(if(state.paused) "Paused · ${state.elapsedMillis/1000}s" else "Recording · ${state.elapsedMillis/1000}s", modifier = Modifier.alpha(if (state.paused) 1f else recordingAlpha))
   if(!state.paused) LinearProgressIndicator(progress={ (state.amplitude/32767f).coerceIn(0f,1f) },modifier=Modifier.fillMaxWidth())
  }
  if(state.amplitudeSamples.isNotEmpty())Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(2.dp),verticalAlignment=androidx.compose.ui.Alignment.CenterVertically){
   state.amplitudeSamples.forEachIndexed{index,sample->
    val accent = when(index % 3){0 -> colors.mustard; 1 -> colors.teal; else -> colors.coral}
    Box(Modifier.width(3.dp).height((3f+(sample/32767f*25f)).dp).background(accent.copy(alpha=if(colors.isAmoled)0.92f else 0.78f)))
   }
  }
  state.file?.let{Text("Saved locally: ${it.name}")}
  if(permissionDenied)Text("Microphone permission was denied. Allow microphone access in app settings to record a memo.",color=androidx.compose.material3.MaterialTheme.colorScheme.error)
  state.error?.let{Text(it,color=androidx.compose.material3.MaterialTheme.colorScheme.error)}
 }
}
