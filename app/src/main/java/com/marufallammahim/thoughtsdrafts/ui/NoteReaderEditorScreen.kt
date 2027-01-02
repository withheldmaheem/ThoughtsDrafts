package com.marufallammahim.thoughtsdrafts.ui

import android.content.Intent
import android.content.Context
import android.content.ContextWrapper
import android.net.Uri
import android.provider.Settings
import android.app.Activity
import androidx.activity.compose.BackHandler
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Redo
import androidx.compose.material.icons.automirrored.rounded.Undo
import androidx.compose.material.icons.outlined.Alarm
import androidx.compose.material.icons.outlined.CheckBox
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.FolderOpen
import androidx.compose.material.icons.outlined.GraphicEq
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.Mic
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.material.icons.outlined.PushPin
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.FormatBold
import androidx.compose.material.icons.rounded.FormatItalic
import androidx.compose.material.icons.rounded.FormatUnderlined
import androidx.compose.material.icons.rounded.Highlight
import androidx.compose.material.icons.rounded.FormatColorText
import androidx.compose.material.icons.rounded.Title
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.automirrored.rounded.FormatListBulleted
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.type
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.core.app.ActivityCompat
import com.marufallammahim.thoughtsdrafts.data.NoteEntity
import com.marufallammahim.thoughtsdrafts.diagnostics.AppDiagnostics
import com.marufallammahim.thoughtsdrafts.data.RichNoteDocument
import com.marufallammahim.thoughtsdrafts.security.VaultNotePayload
import androidx.core.app.NotificationManagerCompat
import com.marufallammahim.thoughtsdrafts.data.ProjectEntity
import com.marufallammahim.thoughtsdrafts.data.VoiceMemoEntity
import com.marufallammahim.thoughtsdrafts.media.AndroidVoicePlayback
import com.marufallammahim.thoughtsdrafts.media.VoiceMemoPanel
import com.marufallammahim.thoughtsdrafts.ui.components.MotionSpecs
import com.marufallammahim.thoughtsdrafts.ui.components.SkeletonRows
import com.marufallammahim.thoughtsdrafts.ui.components.dotGridBackground
import com.marufallammahim.thoughtsdrafts.ui.components.paperPress
import com.marufallammahim.thoughtsdrafts.ui.components.softExtruded
import com.marufallammahim.thoughtsdrafts.ui.theme.LocalThoughtsDraftsColors
import com.marufallammahim.thoughtsdrafts.ui.theme.PaperPalette
import kotlinx.coroutines.launch
import kotlinx.coroutines.delay
import java.io.File
import java.text.DateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import kotlin.coroutines.resume
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import android.media.MediaMetadataRetriever

internal enum class ReaderMode { VIEW, EDIT }

internal fun readerModeAfterSave(current: ReaderMode, explicitSave: Boolean): ReaderMode =
    if (explicitSave) ReaderMode.VIEW else current

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NoteReaderEditorScreen(
    note: NoteEntity?,
    isNewNoteSession: Boolean,
    sessionId: String,
    historyOwner: NotesViewModel,
    category: String,
    projects: List<ProjectEntity>,
    attachments: List<VoiceMemoEntity>,
    vaultUnlocked: Boolean,
    onSave: suspend (NoteEntity) -> Unit,
    onDelete: (NoteEntity) -> Unit,
    onAttach: suspend (String, String) -> Unit,
    onDeleteAttachment: (String) -> Unit,
    onVaultSave: suspend (String, String?) -> Unit,
    onDeletePermanently: suspend (String) -> Unit,
    onVaultUnlock: () -> Unit,
    initialBody: String = "",
    initialProjectId: String? = null,
    startAudioPanel: Boolean = false,
    onBack: () -> Unit,
    onTagClick: (String) -> Unit = {}
) {
    val colors = LocalThoughtsDraftsColors.current
    SideEffect { AppDiagnostics.recordRecompose("NoteReaderEditorScreen") }
    val modeShiftPx = with(androidx.compose.ui.platform.LocalDensity.current) { 8.dp.roundToPx() }
    val context = LocalContext.current
    val keyboard = androidx.compose.ui.platform.LocalSoftwareKeyboardController.current
    val scope = rememberCoroutineScope()
    var mode by rememberSaveable(sessionId) { mutableStateOf(if (isNewNoteSession) ReaderMode.EDIT else ReaderMode.VIEW) }
    LaunchedEffect(mode) {
        delay(180)
        AppDiagnostics.recordAnim("Editor", "edit_view_transition", 180L)
    }
    var title by rememberSaveable(sessionId) { mutableStateOf(note?.title.orEmpty()) }
    var tags by rememberSaveable(sessionId) { mutableStateOf(note?.tags.orEmpty()) }
    var bodyValue by rememberSaveable(sessionId, stateSaver = TextFieldValue.Saver) {
        mutableStateOf(TextFieldValue(note?.body ?: initialBody, TextRange((note?.body ?: initialBody).length)))
    }
    var paperColorKey by rememberSaveable(sessionId) { mutableStateOf(note?.paperColorKey ?: "DEFAULT") }
    var reminderAt by rememberSaveable(sessionId) { mutableStateOf(ReminderDateTime.normalizeStoredMillis(note?.reminderAt)) }
    var pinned by rememberSaveable(sessionId) { mutableStateOf(note?.pinned ?: false) }
    var projectId by rememberSaveable(sessionId) { mutableStateOf(note?.projectId ?: initialProjectId) }
    var noteId by rememberSaveable(sessionId) { mutableStateOf(note?.id ?: sessionId) }
    var initialized by rememberSaveable(sessionId) { mutableStateOf(isNewNoteSession) }
    // The ViewModel owns the bounded history; only the session ID is saveable.
    var menuExpanded by remember { mutableStateOf(false) }
    var memoMenuId by remember { mutableStateOf<String?>(null) }
    var pendingMemoDeleteId by remember { mutableStateOf<String?>(null) }
    var reminderPermissionDenied by rememberSaveable(sessionId) { mutableStateOf(false) }
    var paletteSheetOpen by remember { mutableStateOf(false) }
    // Keep reminder form visibility with the saved note/session across Activity recreation.
    var reminderSheetOpen by rememberSaveable(sessionId) { mutableStateOf(false) }
    var pickDateTimeOpen by rememberSaveable(sessionId) { mutableStateOf(false) }
    var projectPickerOpen by remember { mutableStateOf(false) }
    var vaultConfirmOpen by remember { mutableStateOf(false) }
    var deleteConfirmOpen by remember { mutableStateOf(false) }
    var showAudioPanel by rememberSaveable(sessionId) { mutableStateOf(false) }
    var startAudioHandled by rememberSaveable(sessionId) { mutableStateOf(false) }
    var voicePermissionDenied by rememberSaveable(sessionId) { mutableStateOf(false) }
    var voicePermissionPermanentlyDenied by rememberSaveable(sessionId) { mutableStateOf(false) }
    var audioRecordingActive by rememberSaveable(sessionId) { mutableStateOf(false) }
    var showFormatStrip by remember { mutableStateOf(false) }
    LaunchedEffect(showFormatStrip) {
        delay(180)
        AppDiagnostics.recordAnim("Editor", "format_bar_transition", 180L)
    }
    var checkedExpanded by rememberSaveable(sessionId) { mutableStateOf(false) }
    val checklistSnackbarHostState = remember { SnackbarHostState() }
    var reminderShakeTrigger by remember { mutableIntStateOf(0) }
    var saveCompleted by remember { mutableStateOf(false) }
    var saveStatus by rememberSaveable(sessionId) { mutableStateOf("Saved") }
    val bodyFlash = remember { Animatable(0f) }
    val savePulse = remember { Animatable(1f) }
    val reminderRotation = remember { Animatable(0f) }
    val undoNudge = remember { Animatable(0f) }
    val redoNudge = remember { Animatable(0f) }
    val checklistPulse = remember { Animatable(1f) }
    val permissionLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted -> reminderPermissionDenied = !granted }
    val microphonePermissionLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        voicePermissionDenied = !granted
        val activity = context.findActivityForVoicePermission()
        voicePermissionPermanentlyDenied = !granted && activity != null &&
            !ActivityCompat.shouldShowRequestPermissionRationale(activity, Manifest.permission.RECORD_AUDIO)
        AppDiagnostics.recordAudioMetrics(
            "permission_result",
            if (granted) "granted" else if (voicePermissionPermanentlyDenied) "permanently_denied" else "denied"
        )
        if (granted) {
            voicePermissionPermanentlyDenied = false
            showAudioPanel = true
        }
    }
    fun requestVoicePanel() {
        if (ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED) {
            voicePermissionDenied = false
            voicePermissionPermanentlyDenied = false
            showAudioPanel = true
        } else {
            voicePermissionDenied = false
            AppDiagnostics.recordAudioMetrics(
                "permission_request",
                if (voicePermissionPermanentlyDenied) "permanently_denied" else "denied"
            )
            try {
                microphonePermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
            } catch (error: Exception) {
                AppDiagnostics.recordError("VoiceMemo", "Microphone permission request could not be launched", error)
                voicePermissionDenied = true
                voicePermissionPermanentlyDenied = false
                showAudioPanel = false
            }
        }
    }
    val titleFocus = remember { FocusRequester() }
    val bodyFocus = remember { FocusRequester() }
    val body = bodyValue.text
    val bodyPlainText = remember(body) { RichNoteDocument.toPlainText(body) }
    val bodyCharacterCount = remember(bodyPlainText) { bodyPlainText.length }
    val metadataLabel = remember(note?.updatedAt) { DateFormat.getDateTimeInstance(DateFormat.MEDIUM, DateFormat.SHORT).format(Date(note?.updatedAt ?: System.currentTimeMillis())) }
    val history = historyOwner.editorHistory(sessionId, bodyValue.text)
    val paletteSelection = NoteColorPalette.decode(paperColorKey)
    val selectedBackgroundHex = NoteColorPalette.backgroundHex(paletteSelection.backgroundKey)
    val paperAccent = selectedBackgroundHex?.let { parseColorOr(it, PaperPalette.WarmIvory) } ?: PaperPalette.WarmIvory
    val rawBg = when {
        paletteSelection.backgroundKey == "DEFAULT" && colors.isAmoled -> colors.canvas
        selectedBackgroundHex != null -> parseColorOr(selectedBackgroundHex, PaperPalette.WarmIvory)
        else -> PaperPalette.WarmIvory
    }
    val rawTextColor = if (selectedBackgroundHex != null) parseColorOr(NoteColorPalette.textHex(paletteSelection.textKey, selectedBackgroundHex), colors.ink) else colors.ink
    val bg by animateColorAsState(rawBg, tween(MotionSpecs.PaperBgMillis), label = "paper-bg-color")
    val animatedAccent by animateColorAsState(paperAccent, tween(MotionSpecs.PaperBgMillis), label = "paper-accent-color")
    val animatedTextColor by animateColorAsState(rawTextColor, tween(250), label = "paper-text-color")
    LaunchedEffect(reminderAt) { if (reminderAt != null) reminderShakeTrigger++ }
    LaunchedEffect(reminderShakeTrigger) {
        if (reminderShakeTrigger > 0) {
            reminderRotation.snapTo(0f)
            reminderRotation.animateTo(-14f, tween(44)); reminderRotation.animateTo(14f, tween(44))
            reminderRotation.animateTo(-8f, tween(44)); reminderRotation.animateTo(8f, tween(44))
            reminderRotation.animateTo(0f, tween(44))
        }
    }
    val dirty = title != (note?.title.orEmpty()) || tags != (note?.tags.orEmpty()) ||
        body != (note?.body.orEmpty()) || paperColorKey != (note?.paperColorKey ?: "DEFAULT") ||
        reminderAt != ReminderDateTime.normalizeStoredMillis(note?.reminderAt) || pinned != (note?.pinned ?: false) ||
        projectId != note?.projectId

    LaunchedEffect(note?.id) {
        if (note != null && !initialized) {
            noteId = note.id
            title = note.title
            tags = note.tags
            bodyValue = TextFieldValue(note.body, TextRange(note.body.length))
            paperColorKey = note.paperColorKey
            reminderAt = ReminderDateTime.normalizeStoredMillis(note.reminderAt)
            pinned = note.pinned
            projectId = note.projectId
            historyOwner.resetEditorHistory(sessionId, note.body)
            initialized = true
        }
    }

    fun updateBody(next: TextFieldValue) {
        bodyValue = next
        historyOwner.pushEditorHistory(sessionId, next.text)
    }

    fun makeNote(
        bodyOverride: String = body,
        reminderOverride: Long? = reminderAt,
        paperColorOverride: String = paperColorKey,
        pinnedOverride: Boolean = pinned,
        projectOverride: String? = projectId
    ): NoteEntity {
        val now = System.currentTimeMillis()
        return NoteEntity(
            id = noteId,
            title = title.trim(),
            body = bodyOverride,
            category = category,
            projectId = projectOverride,
            pinned = pinnedOverride,
            archived = note?.archived ?: false,
            createdAt = note?.createdAt ?: now,
            updatedAt = now,
            tags = tags.trim(),
            reminderAt = reminderOverride,
            paperColorKey = paperColorOverride
        )
    }

    fun saveAndView() {
        scope.launch {
            keyboard?.hide()
            val hasContent = title.isNotBlank() || body.isNotBlank() || tags.isNotBlank() || attachments.isNotEmpty()
            if (note == null && !hasContent) {
                mode = ReaderMode.VIEW
                return@launch
            }
            AppDiagnostics.recordTap("Editor", "save_note")
            saveStatus = "Saving…"
            val saved = makeNote()
            AppDiagnostics.measureActionSuspend("Editor", "save_note") { onSave(saved) }
            noteId = saved.id
            saveStatus = "Saved"
            saveCompleted = true
            savePulse.snapTo(1f)
            savePulse.animateTo(1.22f, tween(90))
            savePulse.animateTo(1f, tween(90))
            saveCompleted = false
            mode = readerModeAfterSave(mode, explicitSave = true)
            showAudioPanel = false
            showFormatStrip = false
        }
    }

    fun saveDraftAndLeave() {
        scope.launch {
            val hasContent = title.isNotBlank() || body.isNotBlank() || tags.isNotBlank() || attachments.isNotEmpty()
            if (dirty && (note != null || hasContent)) {
                AppDiagnostics.recordTap("Editor", "save_and_leave")
                saveStatus = "Saving…"
                AppDiagnostics.measureActionSuspend("Editor", "save_before_exit") { onSave(makeNote()) }
                saveStatus = "Saved"
            }
            onBack()
        }
    }

    LaunchedEffect(title, tags, body, paperColorKey, reminderAt, pinned, projectId, attachments.size, dirty) {
        val hasContent = title.isNotBlank() || body.isNotBlank() || tags.isNotBlank() || attachments.isNotEmpty()
        if (!dirty || (note == null && !hasContent)) return@LaunchedEffect
        kotlinx.coroutines.delay(700)
        AppDiagnostics.measureActionSuspend("Editor", "autosave") { onSave(makeNote()) }
    }

    val lifecycleOwner = LocalLifecycleOwner.current
    LaunchedEffect(startAudioPanel, lifecycleOwner, sessionId) {
        if (startAudioPanel && !startAudioHandled) {
            suspend fun requestAfterResume() {
                androidx.compose.runtime.withFrameNanos { }
                // The Audio quick action applies once; recreation must not reopen the panel.
                startAudioHandled = true
                requestVoicePanel()
            }
            if (lifecycleOwner.lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED)) {
                requestAfterResume()
            } else {
                kotlinx.coroutines.suspendCancellableCoroutine<Unit> { continuation ->
                    val resumeObserver = object : LifecycleEventObserver {
                        override fun onStateChanged(source: androidx.lifecycle.LifecycleOwner, event: Lifecycle.Event) {
                            if (event == Lifecycle.Event.ON_RESUME && continuation.isActive) {
                                source.lifecycle.removeObserver(this)
                                continuation.resume(Unit)
                            }
                        }
                    }
                    lifecycleOwner.lifecycle.addObserver(resumeObserver)
                    continuation.invokeOnCancellation { lifecycleOwner.lifecycle.removeObserver(resumeObserver) }
                }
                requestAfterResume()
            }
        }
    }
    val currentDirty = rememberUpdatedState(dirty)
    val currentHasContent = rememberUpdatedState(note != null || title.isNotBlank() || body.isNotBlank() || tags.isNotBlank() || attachments.isNotEmpty())
    val currentMakeNote = rememberUpdatedState(newValue = { makeNote() })
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if ((event == Lifecycle.Event.ON_PAUSE || event == Lifecycle.Event.ON_STOP) && currentDirty.value && currentHasContent.value) {
                scope.launch {
                    onSave(currentMakeNote.value())
                }
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    BackHandler { saveDraftAndLeave() }

    Column(
        Modifier.fillMaxSize().background(bg)
            .then(if (colors.isAmoled) Modifier else Modifier.dotGridBackground(colors.mutedInk.copy(alpha = .14f), 14.dp, .7.dp))
            .then(if (colors.isAmoled && paletteSelection.backgroundKey != "DEFAULT") Modifier.border(1.dp, animatedAccent.copy(alpha = .72f)) else Modifier)
            .statusBarsPadding()
    ) {
        Row(
            Modifier.fillMaxWidth().heightIn(min = 56.dp).then(if (paletteSelection.backgroundKey != "DEFAULT") Modifier.background(animatedAccent.copy(alpha = if (colors.isAmoled) .14f else .10f)) else Modifier).padding(horizontal = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = ::saveDraftAndLeave, modifier = Modifier.size(48.dp)) {
                Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back", tint = colors.ink)
            }
            Spacer(Modifier.weight(1f))
            AnimatedContent(
                targetState = mode,
                transitionSpec = { (fadeIn(tween(160)) + androidx.compose.animation.slideInHorizontally(tween(160)) { it / 5 }) togetherWith (fadeOut(tween(120)) + androidx.compose.animation.slideOutHorizontally(tween(120)) { -it / 5 }) },
                label = "editor-topbar-actions"
            ) { actionMode ->
                if (actionMode == ReaderMode.VIEW) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                        IconButton(onClick = { paletteSheetOpen = true }, modifier = Modifier.size(48.dp)) { Icon(Icons.Outlined.Palette, contentDescription = "Paper color", tint = colors.ink) }
                        val shareText = listOf(title.trim(), RichNoteDocument.toPlainText(body).trim()).filter { it.isNotBlank() }.joinToString("\n\n")
                        val shareEnabled = shareText.isNotBlank()
                        IconButton(enabled = shareEnabled, onClick = {
                            if (!shareEnabled) {
                                android.widget.Toast.makeText(context, "No content to share", android.widget.Toast.LENGTH_SHORT).show()
                                return@IconButton
                            }
                            val intent = Intent(Intent.ACTION_SEND).apply { type = "text/plain"; putExtra(Intent.EXTRA_TEXT, shareText) }
                            try { context.startActivity(Intent.createChooser(intent, "Share note")) }
                            catch (_: android.content.ActivityNotFoundException) {
                                android.widget.Toast.makeText(context, "No app available to share", android.widget.Toast.LENGTH_SHORT).show()
                            }
                        }, modifier = Modifier.size(48.dp)) {
                            Icon(Icons.Outlined.Share, contentDescription = "Share note", tint = colors.ink.copy(alpha = if (shareEnabled) 1f else .38f))
                        }
                        Box {
                            IconButton(onClick = { menuExpanded = true }, modifier = Modifier.size(48.dp)) { Icon(Icons.Rounded.MoreVert, contentDescription = "More actions", tint = colors.ink) }
                            DropdownMenu(expanded = menuExpanded, onDismissRequest = { menuExpanded = false }) {
                                DropdownMenuItem(text = { Text("Reminder") }, leadingIcon = { Icon(Icons.Outlined.Alarm, null) }, onClick = { menuExpanded = false; reminderSheetOpen = true })
                                DropdownMenuItem(text = { Text(if (pinned) "Unpin" else "Pin") }, leadingIcon = { Icon(Icons.Outlined.PushPin, null) }, onClick = { menuExpanded = false; val nextPinned = !pinned; pinned = nextPinned; scope.launch { onSave(makeNote(pinnedOverride = nextPinned)) } })
                                DropdownMenuItem(text = { Text("Move to Project") }, leadingIcon = { Icon(Icons.Outlined.FolderOpen, null) }, onClick = { menuExpanded = false; projectPickerOpen = true })
                                DropdownMenuItem(text = { Text("Hide to Vault") }, leadingIcon = { Icon(Icons.Outlined.Lock, null) }, onClick = { menuExpanded = false; vaultConfirmOpen = true })
                                DropdownMenuItem(text = { Text("Delete", color = colors.coral) }, onClick = { menuExpanded = false; deleteConfirmOpen = true })
                            }
                        }
                    }
                } else {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                        IconButton(onClick = {
                            AppDiagnostics.recordTap("Editor", "undo")
                            scope.launch { undoNudge.animateTo(-4f, tween(60)); undoNudge.animateTo(0f, tween(60)) }
                            val previous = historyOwner.undoEditorHistory(sessionId, bodyValue.text)
                            val cursor = bodyValue.selection.start.coerceIn(0, previous.current.length)
                            bodyValue = TextFieldValue(previous.current, TextRange(cursor))
                        }, enabled = history.canUndo, modifier = Modifier.size(48.dp)) {
                            val undoAlpha by animateFloatAsState(if (history.canUndo) 1f else .38f, tween(120), label = "undo-alpha")
                            Icon(Icons.AutoMirrored.Rounded.Undo, contentDescription = "Undo", tint = colors.ink.copy(alpha = undoAlpha), modifier = Modifier.graphicsLayer { translationX = undoNudge.value.dp.toPx() })
                        }
                        IconButton(onClick = {
                            AppDiagnostics.recordTap("Editor", "redo")
                            scope.launch { redoNudge.animateTo(4f, tween(60)); redoNudge.animateTo(0f, tween(60)) }
                            val next = historyOwner.redoEditorHistory(sessionId, bodyValue.text)
                            val cursor = bodyValue.selection.start.coerceIn(0, next.current.length)
                            bodyValue = TextFieldValue(next.current, TextRange(cursor))
                        }, enabled = history.canRedo, modifier = Modifier.size(48.dp)) {
                            val redoAlpha by animateFloatAsState(if (history.canRedo) 1f else .38f, tween(120), label = "redo-alpha")
                            Icon(Icons.AutoMirrored.Rounded.Redo, contentDescription = "Redo", tint = colors.ink.copy(alpha = redoAlpha), modifier = Modifier.graphicsLayer { translationX = redoNudge.value.dp.toPx() })
                        }
                        Box(Modifier.sizeIn(minWidth = 48.dp, minHeight = 48.dp), contentAlignment = Alignment.Center) {
                            Row(Modifier.heightIn(min = 40.dp).background(colors.coral, RoundedCornerShape(20.dp)).paperPress(onClick = ::saveAndView).padding(horizontal = 12.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                                Icon(Icons.Rounded.Check, contentDescription = null, tint = Color.White, modifier = Modifier.size(18.dp).graphicsLayer { scaleX = savePulse.value; scaleY = savePulse.value })
                                AnimatedContent(targetState = saveCompleted, transitionSpec = { fadeIn(tween(100)) togetherWith fadeOut(tween(80)) }, label = "save-confirmation-label") { completed ->
                                    Text(if (completed) "Saved" else "Save", color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                                }
                            }
                        }
                    }
                }
            }
        }

        AnimatedContent(
            targetState = mode,
            transitionSpec = {
                (fadeIn(tween(180)) + slideInVertically(tween(180)) { modeShiftPx }) togetherWith
                    (fadeOut(tween(180)) + slideOutVertically(tween(180)) { -modeShiftPx })
            },
            label = "note-reader-editor-mode",
            modifier = Modifier.weight(1f).fillMaxWidth()
        ) { activeMode ->
            if (note == null && !isNewNoteSession) {
                SkeletonRows(count = 4, modifier = Modifier.fillMaxSize().padding(18.dp))
            } else if (activeMode == ReaderMode.VIEW) {
                Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 20.dp, vertical = 8.dp)) {
                    Text(NotePresentation.homeCardTitle(title, body), color = animatedTextColor, fontSize = 24.sp, fontWeight = FontWeight.Bold, textDecoration = if (NotePresentation.allChecklistItemsChecked(body)) androidx.compose.ui.text.style.TextDecoration.LineThrough else androidx.compose.ui.text.style.TextDecoration.None,
                        modifier = Modifier.fillMaxWidth().clickable { mode = ReaderMode.EDIT; scope.launch { titleFocus.requestFocus() } })
                    Spacer(Modifier.height(6.dp))
                    val metadata = metadataLabel
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(metadata + " • " + bodyCharacterCount.toString() + " chars • " + saveStatus, color = animatedTextColor.copy(alpha = .68f), fontSize = 11.sp)
                        AnimatedVisibility(visible = reminderAt != null, enter = fadeIn(tween(160)) + scaleIn(tween(160)), exit = fadeOut(tween(120))) {
                            reminderAt?.let {
                            Surface(color = if (colors.isAmoled) colors.surface else PaperPalette.WarmIvory, shape = RoundedCornerShape(50)) {
                                Row(Modifier.padding(horizontal = 7.dp, vertical = 3.dp), verticalAlignment = Alignment.CenterVertically) {
                                    Icon(Icons.Outlined.Alarm, contentDescription = null, tint = colors.ink, modifier = Modifier.size(14.dp).graphicsLayer { rotationZ = reminderRotation.value })
                                    Text(DateFormat.getDateTimeInstance(DateFormat.SHORT, DateFormat.SHORT).format(Date(it)), color = colors.ink, fontSize = 11.sp)
                                }
                            }
                            }
                        }
                    }
                    if (tags.isNotBlank()) {
                        Row(Modifier.padding(top = 10.dp).animateContentSize(MotionSpecs.ContentSpring).horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                            tags.split(',').map { it.trim() }.filter { it.isNotBlank() }.forEach { tag ->
                                Surface(modifier = Modifier.clickable { onTagClick(tag) }, color = if (colors.isAmoled) colors.surface else PaperPalette.WarmIvory, shape = RoundedCornerShape(50)) {
                                    Text("#" + tag, Modifier.padding(horizontal = 8.dp, vertical = 4.dp), color = colors.ink, fontSize = 12.sp)
                                }
                            }
                        }
                    }
                    if (attachments.isNotEmpty()) {
                        Spacer(Modifier.height(8.dp))
                        attachments.forEach { memo ->
                            Row(
                                Modifier.fillMaxWidth().heightIn(min = 48.dp).padding(vertical = 2.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(Icons.Outlined.GraphicEq, contentDescription = "Audio attachment", tint = colors.ink)
                                Spacer(Modifier.weight(1f))
                                VoiceMemoPlaybackRowV3(memo.filePath)
                                IconButton(onClick = { AppDiagnostics.recordTap("Audio", "delete_voice_memo"); pendingMemoDeleteId = memo.id }, modifier = Modifier.size(48.dp)) {
                                    Icon(Icons.Outlined.Delete, contentDescription = "Delete audio attachment", tint = colors.coral)
                                }
                            }
                        }
                    }
                    Spacer(Modifier.height(16.dp))
                    val checkedChecklistItems = NotePresentation.checkedItems(body)
                    body.lines().forEachIndexed { lineIndex, line ->
                        when {
                            line.startsWith("- [ ] ") || line.startsWith("- [x] ") || line.startsWith("- [X] ") -> {
                                val checked = line.startsWith("- [x] ", true)
                                val label = line.removeRange(0, 6)
                                if (!checked) {
                                Row(Modifier.fillMaxWidth().heightIn(min = 48.dp).clickable {
                                    val updated = NotePresentation.toggleChecklistLine(body, lineIndex, !checked)
                                    updateBody(TextFieldValue(updated, TextRange(updated.length)))
                                    scope.launch { onSave(makeNote(bodyOverride = updated)) }
                                }, verticalAlignment = Alignment.CenterVertically) {
                                    PaperCheckbox(checked = checked, onChecked = { value ->
                                        AppDiagnostics.recordTap("Editor", "toggle_checklist")
                                        val updated = NotePresentation.toggleChecklistLine(body, lineIndex, value)
                                        updateBody(TextFieldValue(updated, TextRange(updated.length)))
                                        scope.launch { onSave(makeNote(bodyOverride = updated)) }
                                    })
                                    val strikeProgress by animateFloatAsState(if (checked) 1f else 0f, tween(MotionSpecs.CheckboxMillis), label = "check-strike")
                                    val textAlpha by animateFloatAsState(if (checked) .5f else 1f, tween(MotionSpecs.CheckboxMillis), label = "check-alpha")
                                    Text(NotePresentation.markdownAnnotatedLine(label), Modifier.weight(1f).drawWithContent {
                                        drawContent()
                                        if (strikeProgress > 0f) drawLine(animatedTextColor.copy(alpha = .65f), androidx.compose.ui.geometry.Offset(0f, size.height / 2f), androidx.compose.ui.geometry.Offset(size.width * strikeProgress, size.height / 2f), 1.5.dp.toPx())
                                    }.graphicsLayer { alpha = textAlpha }.clickable { mode = ReaderMode.EDIT; scope.launch { bodyFocus.requestFocus(); bodyFlash.snapTo(1f); bodyFlash.animateTo(0f, tween(240)) } }, color = animatedTextColor, fontSize = 16.sp)
                                }
                                }
                            }
                            line.isNotBlank() -> {
                                val headingLevel = NotePresentation.headingLevel(line)
                                Text(
                                    text = NotePresentation.markdownAnnotatedLine(line),
                                    modifier = Modifier.fillMaxWidth().clickable { mode = ReaderMode.EDIT; scope.launch { bodyFocus.requestFocus(); bodyFlash.snapTo(1f); bodyFlash.animateTo(0f, tween(240)) } }.padding(vertical = 3.dp),
                                    color = animatedTextColor,
                                    fontSize = when (headingLevel) { 1 -> 22.sp; 2 -> 19.sp; 3 -> 17.sp; else -> 16.sp },
                                    fontWeight = if (headingLevel > 0) FontWeight.SemiBold else FontWeight.Normal,
                                    lineHeight = if (headingLevel > 0) 28.sp else 24.sp
                                )
                            }
                            else -> Spacer(Modifier.height(8.dp))
                        }
                    }
                    if (checkedChecklistItems.isNotEmpty()) {
                        Row(Modifier.fillMaxWidth().heightIn(min = 48.dp), verticalAlignment = Alignment.CenterVertically) {
                            Text("Checked items (" + checkedChecklistItems.size + ")", Modifier.weight(1f), color = animatedTextColor.copy(alpha = .72f), fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
                            TextButton(onClick = {
                                AppDiagnostics.recordTap("Editor", "delete_checked_checklist_items")
                                val previousBody = body
                                val updated = NotePresentation.deleteCheckedItems(body)
                                updateBody(TextFieldValue(updated, TextRange(updated.length)))
                                scope.launch {
                                    onSave(makeNote(bodyOverride = updated))
                                    val result = checklistSnackbarHostState.showSnackbar(
                                        message = "Deleted checked items",
                                        actionLabel = "Undo",
                                        withDismissAction = true,
                                        duration = SnackbarDuration.Short
                                    )
                                    if (result == SnackbarResult.ActionPerformed) {
                                        updateBody(TextFieldValue(previousBody, TextRange(previousBody.length)))
                                        onSave(makeNote(bodyOverride = previousBody))
                                    }
                                }
                            }, modifier = Modifier.heightIn(min = 48.dp)) { Text("Delete checked items", color = colors.coral, fontSize = 11.sp) }
                            IconButton(onClick = { checkedExpanded = !checkedExpanded }, modifier = Modifier.size(48.dp)) {
                                Icon(Icons.Rounded.ExpandMore, contentDescription = if (checkedExpanded) "Collapse checked items" else "Expand checked items", tint = colors.mutedInk, modifier = Modifier.graphicsLayer { rotationZ = if (checkedExpanded) 180f else 0f })
                            }
                        }
                        AnimatedVisibility(visible = checkedExpanded, enter = expandVertically(tween(160)) + fadeIn(tween(140)), exit = shrinkVertically(tween(120)) + fadeOut(tween(100))) {
                            Column {
                                checkedChecklistItems.forEach { item ->
                                    Row(Modifier.fillMaxWidth().heightIn(min = 48.dp).clickable {
                                        AppDiagnostics.recordTap("Editor", "toggle_checked_checklist_item")
                                        val updated = NotePresentation.toggleChecklistLine(body, item.lineIndex, false)
                                        updateBody(TextFieldValue(updated, TextRange(updated.length)))
                                        scope.launch { onSave(makeNote(bodyOverride = updated)) }
                                    }, verticalAlignment = Alignment.CenterVertically) {
                                        PaperCheckbox(checked = true, onChecked = {
                                            val updated = NotePresentation.toggleChecklistLine(body, item.lineIndex, false)
                                            updateBody(TextFieldValue(updated, TextRange(updated.length)))
                                            scope.launch { onSave(makeNote(bodyOverride = updated)) }
                                        })
                                        Text(NotePresentation.markdownAnnotatedLine(item.text), Modifier.weight(1f), color = animatedTextColor.copy(alpha = .55f), textDecoration = androidx.compose.ui.text.style.TextDecoration.LineThrough, fontSize = 15.sp)
                                    }
                                }
                            }
                        }
                    }
                    Spacer(Modifier.height(80.dp))
                }
            } else {
                Column(Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(horizontal = 20.dp, vertical = 8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    BasicTextField(
                        value = title,
                        onValueChange = { title = it },
                        modifier = Modifier.fillMaxWidth().focusRequester(titleFocus),
                        textStyle = MaterialTheme.typography.headlineSmall.copy(color = animatedTextColor, fontWeight = FontWeight.Bold, fontSize = 24.sp),
                        cursorBrush = SolidColor(animatedTextColor),
                        decorationBox = { inner -> Box { if (title.isEmpty()) Text("Title", color = animatedTextColor.copy(alpha = .50f), fontSize = 24.sp, fontWeight = FontWeight.Bold); inner() } }
                    )
                    Text(DateFormat.getDateTimeInstance(DateFormat.MEDIUM, DateFormat.SHORT).format(Date(note?.updatedAt ?: System.currentTimeMillis())) + " • " + bodyCharacterCount.toString() + " chars • " + saveStatus, color = animatedTextColor.copy(alpha = .68f), fontSize = 11.sp)
                    BasicTextField(
                        value = tags,
                        onValueChange = { tags = it },
                        modifier = Modifier.fillMaxWidth().padding(vertical = 3.dp),
                        singleLine = true,
                        textStyle = MaterialTheme.typography.bodySmall.copy(color = animatedTextColor.copy(alpha = .78f), fontSize = 13.sp),
                        cursorBrush = SolidColor(animatedTextColor),
                        decorationBox = { inner -> Box { if (tags.isEmpty()) Text("#tags", color = animatedTextColor.copy(alpha = .50f), fontSize = 13.sp); inner() } }
                    )
                    BasicTextField(
                        value = bodyValue,
                        onValueChange = { value ->
                            val recovered = ChecklistFormatting.recoverBackspaceFromIme(bodyValue, value)
                            updateBody(recovered ?: ChecklistFormatting.continueChecklistOnEnter(value))
                        },
                        modifier = Modifier.fillMaxWidth().heightIn(min = 300.dp).background(paperAccent.copy(alpha = .14f * bodyFlash.value), RoundedCornerShape(6.dp)).focusRequester(bodyFocus).onPreviewKeyEvent { event ->
                            if (event.type == KeyEventType.KeyDown && event.key == Key.Backspace) {
                                val updated = ChecklistFormatting.backspaceAtChecklistStart(bodyValue)
                                if (updated != null) { updateBody(updated); true } else false
                            } else false
                        },
                        textStyle = MaterialTheme.typography.bodyLarge.copy(color = animatedTextColor, fontSize = 16.sp, lineHeight = 24.sp),
                        cursorBrush = SolidColor(animatedTextColor),
                        visualTransformation = RichNoteVisualTransformation,
                        decorationBox = { inner -> Box(contentAlignment = Alignment.TopStart) { if (body.isEmpty()) Text("Start typing...", color = animatedTextColor.copy(alpha = .50f), fontSize = 16.sp); inner() } }
                    )
                    Spacer(Modifier.height(70.dp))
                }
            }
        }

        if (mode == ReaderMode.EDIT) {
            Column(Modifier.fillMaxWidth().navigationBarsPadding().imePadding()) {
                if (voicePermissionDenied && !showAudioPanel) {
                    Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                        Text("Microphone access is needed to record a voice memo.", Modifier.weight(1f), color = colors.mutedInk, style = MaterialTheme.typography.bodySmall)
                        if (voicePermissionPermanentlyDenied) {
                            TextButton(onClick = {
                                val settingsIntent = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:" + context.packageName))
                                try { context.startActivity(settingsIntent) } catch (error: Exception) {
                                    AppDiagnostics.recordError("VoiceMemo", "Could not open app settings", error)
                                    voicePermissionDenied = true
                                }
                            }, modifier = Modifier.heightIn(min = 48.dp)) { Text("Open Settings", color = colors.coral) }
                        } else {
                            TextButton(onClick = ::requestVoicePanel, modifier = Modifier.heightIn(min = 48.dp)) { Text("Try again", color = colors.coral) }
                        }
                    }
                }
                AnimatedVisibility(visible = showAudioPanel, modifier = Modifier.animateContentSize(MotionSpecs.ContentSpring), enter = expandVertically(tween(180)) + fadeIn(tween(160)), exit = shrinkVertically(tween(140)) + fadeOut(tween(110))) {
                    VoiceMemoPanel(
                        autoStart = showAudioPanel,
                        onRequestPermission = ::requestVoicePanel,
                        permissionState = when {
                            voicePermissionPermanentlyDenied -> "permanently_denied"
                            voicePermissionDenied -> "denied"
                            ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED -> "granted"
                            else -> "denied"
                        },
                        onRecordingStateChanged = { recording -> audioRecordingActive = recording; if (recording) keyboard?.hide() },
                        onSaved = { path ->
                            val draft = makeNote().copy(title = title.trim().ifBlank { "Voice Note" })
                            onSave(draft)
                            onAttach(draft.id, path)
                            noteId = draft.id
                        }
                    )
                }
                AnimatedVisibility(visible = showFormatStrip, enter = expandVertically(tween(160)) + fadeIn(tween(140)), exit = shrinkVertically(tween(120)) + fadeOut(tween(100))) {
                    Row(Modifier.fillMaxWidth().animateContentSize(MotionSpecs.ContentSpring).horizontalScroll(rememberScrollState()).padding(horizontal = 12.dp, vertical = 2.dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        val formats = listOf(
                            Triple("Bold", "**", Icons.Rounded.FormatBold), Triple("Italic", "~", Icons.Rounded.FormatItalic),
                            Triple("Underline", "__", Icons.Rounded.FormatUnderlined), Triple("Highlight", "==", Icons.Rounded.Highlight),
                            Triple("Accent", "^^", Icons.Rounded.FormatColorText), Triple("Heading", "### ", Icons.Rounded.Title),
                            Triple("Bullet", "- ", Icons.AutoMirrored.Rounded.FormatListBulleted), Triple("Code", "CODE", Icons.Rounded.Code)
                        )
                        val activeFormats = EditorFormatting.activeFormats(bodyValue)
                        formats.forEach { (label, marker, icon) ->
                            val active = label in activeFormats
                            val fillTarget = if (active) { if (colors.isAmoled) colors.mustard.copy(alpha = .24f) else colors.mustard } else colors.surface
                            val borderTarget = if (active) { if (colors.isAmoled) colors.mustard else colors.ink } else colors.border
                            val fill by animateColorAsState(fillTarget, tween(150), label = "format-${label.lowercase()}-fill")
                            val borderColor by animateColorAsState(borderTarget, tween(150), label = "format-${label.lowercase()}-border")
                            Box(Modifier.sizeIn(minWidth = 44.dp, minHeight = 44.dp).background(fill, RoundedCornerShape(10.dp))
                                .border(if (active) 1.5.dp else 1.dp, borderColor, RoundedCornerShape(10.dp))
                                .semantics { selected = active }
                                .clickable {
                                    AppDiagnostics.recordTap("Editor", "format_${label.lowercase()}")
                                    updateBody(EditorFormatting.apply(bodyValue, marker))
                                }, contentAlignment = Alignment.Center
                            ) { Icon(icon, contentDescription = label, tint = if (active) colors.ink else colors.mutedInk, modifier = Modifier.size(20.dp)) }
                        }
                    }
                }
                Row(Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp).height(56.dp).softExtruded(cornerRadius = 24.dp).background(colors.surface, RoundedCornerShape(24.dp)).border(1.dp, colors.border, RoundedCornerShape(24.dp)).padding(horizontal = 4.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceEvenly) {
                    IconButton(onClick = { if (showAudioPanel) showAudioPanel = false else requestVoicePanel() }, modifier = Modifier.size(48.dp)) {
                        Icon(
                            Icons.Outlined.GraphicEq,
                            contentDescription = if (audioRecordingActive) "Hide voice strip and save recording" else "Voice",
                            tint = colors.ink
                        )
                    }
                    IconButton(onClick = { updateBody(EditorFormatting.apply(bodyValue, "- [ ] ")) }, modifier = Modifier.size(48.dp)) { Icon(Icons.Outlined.CheckBox, contentDescription = "Checklist", tint = colors.ink) }
                    IconButton(onClick = { paletteSheetOpen = true }, modifier = Modifier.size(48.dp)) { Icon(Icons.Outlined.Palette, contentDescription = "Color", tint = colors.ink) }
                    val tFill by animateColorAsState(if (showFormatStrip) { if (colors.isAmoled) colors.mustard.copy(alpha = .24f) else colors.mustard } else colors.surface, tween(150), label = "format-t-fill")
                    val tBorder by animateColorAsState(if (showFormatStrip) { if (colors.isAmoled) colors.mustard else colors.ink } else colors.border, tween(150), label = "format-t-border")
                    Box(Modifier.size(48.dp).background(tFill, RoundedCornerShape(10.dp)).border(if (showFormatStrip) 1.5.dp else 1.dp, tBorder, RoundedCornerShape(10.dp)).semantics { selected = showFormatStrip }.clickable { showFormatStrip = !showFormatStrip }, contentAlignment = Alignment.Center) {
                        Text("T", color = colors.ink, fontWeight = FontWeight.Bold, fontSize = 20.sp, fontFamily = androidx.compose.ui.text.font.FontFamily.Serif)
                    }
                }
            }
        }
        Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.BottomCenter) { SnackbarHost(hostState = checklistSnackbarHostState, modifier = Modifier.padding(horizontal = 12.dp)) }
        AnimatedVisibility(visible = mode == ReaderMode.VIEW, enter = fadeIn(tween(160)) + slideInVertically(tween(160)) { it / 2 } + scaleIn(tween(160), initialScale = .85f), exit = fadeOut(tween(120)) + slideOutVertically(tween(120)) { it / 2 } + scaleOut(tween(120), targetScale = .85f)) {
            Box(Modifier.fillMaxWidth().navigationBarsPadding().padding(end = 16.dp, bottom = 12.dp), contentAlignment = Alignment.CenterEnd) {
                Row(
                    Modifier.heightIn(min = 48.dp).softExtruded(cornerRadius = 24.dp)
                        .background(colors.coral, RoundedCornerShape(50))
                        .paperPress(onClick = { mode = ReaderMode.EDIT })
                        .padding(horizontal = 18.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(7.dp)
                ) {
                    Icon(Icons.Outlined.Edit, contentDescription = null, tint = PaperPalette.Ink)
                    Text("Edit", color = PaperPalette.Ink, fontWeight = FontWeight.Bold)
                }
            }
        }
    }

    if (reminderPermissionDenied) {
        AlertDialog(
            onDismissRequest = { reminderPermissionDenied = false },
            title = { Text("Notifications are disabled") },
            text = { Text("Your reminder is saved on this device, but Android will not show it until notification permission is enabled for ThoughtsDrafts.") },
            confirmButton = { TextButton(onClick = { reminderPermissionDenied = false }) { Text("OK") } }
        )
    }

    if (reminderSheetOpen) {
        ModalBottomSheet(onDismissRequest = { reminderSheetOpen = false }, containerColor = colors.surface) {
            Column(Modifier.fillMaxWidth().padding(18.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Reminder", color = colors.ink, fontWeight = FontWeight.Bold, fontSize = 20.sp)
                if (reminderPermissionDenied) Text("Reminder saved, but notifications are disabled. Enable notifications in Android Settings to receive it.", color = colors.coral, style = MaterialTheme.typography.bodySmall)
                listOf(
                    "In 1 hour" to { Calendar.getInstance().apply { add(Calendar.HOUR_OF_DAY, 1) }.timeInMillis },
                    "Tonight 8:00 PM" to { Calendar.getInstance().apply { set(Calendar.HOUR_OF_DAY, 20); set(Calendar.MINUTE, 0); set(Calendar.SECOND, 0); if (timeInMillis <= System.currentTimeMillis()) add(Calendar.DAY_OF_YEAR, 1) }.timeInMillis },
                    "Tomorrow 9:00 AM" to { Calendar.getInstance().apply { add(Calendar.DAY_OF_YEAR, 1); set(Calendar.HOUR_OF_DAY, 9); set(Calendar.MINUTE, 0); set(Calendar.SECOND, 0) }.timeInMillis }
                ).forEach { (label, time) ->
                    Box(
                        Modifier.fillMaxWidth().heightIn(min = 48.dp).paperPress(onClick = {
                            val triggerAt = time()
                            reminderAt = triggerAt
                            reminderSheetOpen = false
                            if (Build.VERSION.SDK_INT >= 33 && ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) {
                                permissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                            } else if (!NotificationManagerCompat.from(context).areNotificationsEnabled()) {
                                reminderPermissionDenied = true
                            }
                            scope.launch { onSave(makeNote(reminderOverride = triggerAt)) }
                        }).padding(horizontal = 10.dp),
                        contentAlignment = Alignment.CenterStart
                    ) { Text(label, color = colors.ink) }
                }
                TextButton(onClick = {
                    reminderSheetOpen = false
                    pickDateTimeOpen = true
                }, modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)) { Text("Pick date & time", color = colors.ink) }
                if (reminderAt != null) {
                    TextButton(onClick = { reminderAt = null; reminderSheetOpen = false; scope.launch { onSave(makeNote(reminderOverride = null)) } }, modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)) {
                        Text("Remove reminder", color = colors.coral)
                    }
                }
            }
        }
    }

    if (pickDateTimeOpen) {
        val nowMillis = System.currentTimeMillis()
        val dateState = rememberDatePickerState(
            initialSelectedDateMillis = ReminderDateTime.toPickerUtcMillis(reminderAt, nowMillis)
        )
        val (initialHour, initialMinute) = ReminderDateTime.localTime(reminderAt, nowMillis)
        val timeState = rememberTimePickerState(
            initialHour = initialHour,
            initialMinute = initialMinute,
            is24Hour = false
        )
        AlertDialog(
            onDismissRequest = { pickDateTimeOpen = false },
            title = { Text("Choose reminder date and time") },
            text = {
                Column(Modifier.heightIn(max = 500.dp).verticalScroll(rememberScrollState())) {
                    DatePicker(dateState)
                    TimePicker(timeState)
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    val triggerAt = ReminderDateTime.fromPickerUtcMillis(
                        dateState.selectedDateMillis,
                        System.currentTimeMillis(),
                        timeState.hour,
                        timeState.minute
                    )
                    reminderAt = triggerAt
                    pickDateTimeOpen = false
                    if (Build.VERSION.SDK_INT >= 33 && ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) {
                        permissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                    } else if (!NotificationManagerCompat.from(context).areNotificationsEnabled()) {
                        reminderPermissionDenied = true
                    }
                    scope.launch { onSave(makeNote(reminderOverride = triggerAt)) }
                }) { Text("Set reminder") }
            },
            dismissButton = { TextButton(onClick = { pickDateTimeOpen = false }) { Text("Cancel") } }
        )
    }

    if (projectPickerOpen) {
        AlertDialog(
            onDismissRequest = { projectPickerOpen = false },
            title = { Text("Move to Project") },
            text = {
                Column {
                    TextButton(onClick = { projectId = null; projectPickerOpen = false; scope.launch { onSave(makeNote(projectOverride = null)) } }) { Text("No project") }
                    projects.filterNot { it.archived }.forEach { project ->
                        TextButton(onClick = { projectId = project.id; projectPickerOpen = false; scope.launch { onSave(makeNote(projectOverride = project.id)) } }) { Text(project.name) }
                    }
                }
            },
            confirmButton = { TextButton(onClick = { projectPickerOpen = false }) { Text("Close") } }
        )
    }

    if (vaultConfirmOpen) {
        AlertDialog(
            onDismissRequest = { vaultConfirmOpen = false },
            title = { Text("Hide to Vault?") },
            text = {
                Text(
                    when {
                        !vaultUnlocked -> "Unlock Vault before moving this note."
                        attachments.isNotEmpty() -> "The note title, body, and tags will be encrypted. Attached voice memo audio files will be permanently deleted when the plain note is removed; Vault does not currently store audio."
                        else -> "The note title, body, and tags will be encrypted and the plain note removed."
                    }
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    vaultConfirmOpen = false
                    if (!vaultUnlocked) onVaultUnlock()
                    else scope.launch {
                        val source = note ?: makeNote()
                        try {
                            val privateBody = withContext(Dispatchers.Default) { RichNoteDocument.fromMarkdown(body).encode() }
                            val encryptedPayloadInput = withContext(Dispatchers.Default) { VaultNotePayload.encode(title, privateBody, tags) }
                            onVaultSave(encryptedPayloadInput, noteId)
                            onDeletePermanently(source.id)
                            onBack()
                        } catch (cancelled: CancellationException) {
                            throw cancelled
                        } catch (error: Exception) {
                            AppDiagnostics.recordError("Vault", "Could not move note into Vault", error)
                            checklistSnackbarHostState.showSnackbar("Could not secure this note. The original note was kept.")
                        }
                    }
                }) { Text(if (vaultUnlocked) "Encrypt and hide" else "Unlock Vault") }
            },
            dismissButton = { TextButton(onClick = { vaultConfirmOpen = false }) { Text("Cancel") } }
        )
    }

    pendingMemoDeleteId?.let { memoId ->
        AlertDialog(
            onDismissRequest = { pendingMemoDeleteId = null },
            title = { Text("Remove voice memo?") },
            text = { Text("This permanently removes the attached audio file.") },
            confirmButton = { TextButton(onClick = { AppDiagnostics.recordTap("Audio", "confirm_delete_voice_memo"); pendingMemoDeleteId = null; onDeleteAttachment(memoId) }) { Text("Remove", color = colors.coral) } },
            dismissButton = { TextButton(onClick = { pendingMemoDeleteId = null }) { Text("Cancel") } }
        )
    }

    if (deleteConfirmOpen && note != null) {
        AlertDialog(
            onDismissRequest = { deleteConfirmOpen = false },
            title = { Text("Delete note?") },
            text = { Text("You can undo this from the Home screen for 5 seconds.") },
            confirmButton = { TextButton(onClick = { deleteConfirmOpen = false; onDelete(note); onBack() }) { Text("Delete", color = colors.coral) } },
            dismissButton = { TextButton(onClick = { deleteConfirmOpen = false }) { Text("Cancel") } }
        )
    }

    if (paletteSheetOpen) {
        ModalBottomSheet(onDismissRequest = { paletteSheetOpen = false }, containerColor = colors.surface) {
            Column(Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text("Paper color", color = colors.ink, fontWeight = FontWeight.Bold, fontSize = 18.sp)
                NoteColorPalette.backgrounds.chunked(5).forEach { rowColors ->
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly, verticalAlignment = Alignment.CenterVertically) {
                        rowColors.forEach { choice ->
                            val selected = paletteSelection.backgroundKey == choice.key
                            Box(Modifier.size(48.dp).paperPress(onClick = {
                                val nextKey = NoteColorPalette.encode(choice.key, paletteSelection.textKey)
                                paperColorKey = nextKey
                                paletteSheetOpen = false
                                scope.launch { onSave(makeNote(paperColorOverride = nextKey)) }
                            }), contentAlignment = Alignment.Center) {
                                Box(Modifier.size(40.dp).background(parseColorOr(choice.hex, colors.paper), CircleShape).border(if (selected) 2.dp else 1.dp, colors.border, CircleShape), contentAlignment = Alignment.Center) {
                                    val scale by animateFloatAsState(if (selected) 1f else 0f, MotionSpecs.TactileSpring, label = "palette-bg-check")
                                    if (selected) Icon(Icons.Rounded.Check, contentDescription = "Selected " + choice.label, tint = if (NoteColorPalette.contrastRatio("#1F1F1C", choice.hex) > 4.5) Color(0xFF1F1F1C) else Color(0xFFF4F2EA), modifier = Modifier.size(18.dp).graphicsLayer { scaleX = scale; scaleY = scale })
                                }
                            }
                        }
                    }
                }
                Text("Text color", color = colors.ink, fontWeight = FontWeight.SemiBold)
                Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    NoteColorPalette.textColors.forEach { choice ->
                        val selected = paletteSelection.textKey == choice.key
                        val bgHex = selectedBackgroundHex ?: if (colors.isAmoled) "#000000" else "#FAF4E1"
                        val swatchHex = if (choice.key == "AUTO") NoteColorPalette.textHex("AUTO", bgHex) else choice.hex
                        Box(Modifier.size(48.dp).paperPress(onClick = {
                            val nextKey = NoteColorPalette.encode(paletteSelection.backgroundKey, choice.key)
                            paperColorKey = nextKey
                            paletteSheetOpen = false
                            scope.launch { onSave(makeNote(paperColorOverride = nextKey)) }
                        }), contentAlignment = Alignment.Center) {
                            Box(Modifier.size(36.dp).background(parseColorOr(swatchHex, colors.paper), CircleShape).border(if (selected) 2.dp else 1.dp, if (selected) colors.coral else colors.border, CircleShape), contentAlignment = Alignment.Center) {
                                Text(if (choice.key == "AUTO") "Auto" else "A", color = if (choice.key == "AUTO") Color(0xFF1F1F1C) else parseColorOr(choice.hex, colors.paper), fontSize = if (choice.key == "AUTO") 9.sp else 16.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
                Spacer(Modifier.height(16.dp))
            }
        }
    }
}

@Composable
private fun VoiceMemoPlaybackRowV3(path: String) {
    val playback = remember(path) { AndroidVoicePlayback() }
    val colors = LocalThoughtsDraftsColors.current
    val context = LocalContext.current
    var durationLabel by remember(path) { mutableStateOf("0:00") }
    LaunchedEffect(path) {
        val duration = withContext(Dispatchers.IO) {
            val retriever = MediaMetadataRetriever()
            try {
                retriever.setDataSource(path)
                retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)?.toLongOrNull() ?: 0L
            } catch (_: Exception) {
                0L
            } finally {
                try { retriever.release() } catch (error: Exception) { AppDiagnostics.recordError("VoiceMemo", "Metadata retriever release failed", error) }
            }
        }
        durationLabel = "%d:%02d".format(java.util.Locale.getDefault(), duration / 60_000L, (duration / 1_000L) % 60L)
    }
    var playing by remember(path) { mutableStateOf(false) }
    DisposableEffect(playback) { onDispose { playback.stop() } }
    val playScale by animateFloatAsState(if (playing) .85f else 1f, tween(120), label = "memo-play-pop")
    Row(verticalAlignment = Alignment.CenterVertically) {
        IconButton(onClick = {
            if (playing) { playback.stop(); playing = false }
            else {
                val file = File(path)
                try {
                    AppDiagnostics.recordTap("Audio", "play_voice_memo")
                    playback.play(file) { playing = false }
                    playing = true
                } catch (error: Exception) {
                    AppDiagnostics.recordError("VoiceMemo", "Voice memo playback could not start", error)
                    playing = false
                    android.widget.Toast.makeText(context, "Could not play this voice memo", android.widget.Toast.LENGTH_SHORT).show()
                }
            }
        }, modifier = Modifier.size(48.dp)) {
            androidx.compose.animation.Crossfade(targetState = playing, animationSpec = tween(120), label = "memo-play-pause") { active ->
                Icon(if (active) Icons.Filled.Pause else Icons.Filled.PlayArrow, contentDescription = if (active) "Pause voice memo" else "Play voice memo", tint = colors.ink, modifier = Modifier.graphicsLayer { scaleX = playScale; scaleY = playScale })
            }
        }
        Text(durationLabel, color = colors.mutedInk, fontSize = 11.sp, fontFamily = androidx.compose.ui.text.font.FontFamily.Monospace)
        AnimatedVisibility(visible = playing, enter = fadeIn(tween(120)), exit = fadeOut(tween(100))) {
            val pulse = rememberInfiniteTransition(label = "memo-equalizer")
            Row(horizontalArrangement = Arrangement.spacedBy(2.dp), verticalAlignment = Alignment.CenterVertically) {
                repeat(3) { index ->
                    val height by pulse.animateFloat(4f, 11f + index * 2f, androidx.compose.animation.core.infiniteRepeatable(tween(240 + index * 30), repeatMode = RepeatMode.Reverse), label = "memo-bar-$index")
                    Box(Modifier.width(2.5.dp).height(height.dp).background(colors.teal, RoundedCornerShape(50)))
                }
            }
        }
    }
}

private fun Context.findActivityForVoicePermission(): Activity? {
    var current: Context = this
    while (current is ContextWrapper) {
        if (current is Activity) return current
        val next = current.baseContext
        if (next === current) break
        current = next
    }
    return current as? Activity
}


internal object RichNoteVisualTransformation : androidx.compose.ui.text.input.VisualTransformation {
    private val headingPattern = Regex("(?m)^(#{1,3})\\s+")
    private val checklistPattern = Regex("(?m)^(\\s*)-\\s*\\[([ xX])\\]\\s*")
    private val bulletPattern = Regex("(?m)^(\\s*)[-*]\\s+(?!\\[)")
    private val boldPattern = Regex("\\*\\*(.*?)\\*\\*")
    private val underlinePattern = Regex("__(.*?)__")
    private val highlightPattern = Regex("==(.*?)==")
    private val accentPattern = Regex("\\^\\^(.*?)\\^\\^")
    private val tildeItalicPattern = Regex("(?<!~)~([^~]+)~(?!~)")
    private val italicPattern = Regex("(?<![\\w_])_([^_\\n]+)_(?![\\w_])")
    private val codePattern = Regex("`([^`]+)`")
    private val emptyTildePattern = Regex("(?<!~)~~(?!~)")
    private val danglingMarkers = Regex("\\*\\*|__|==|\\^\\^|`|(?<![A-Za-z0-9])_|_(?![A-Za-z0-9])")
    override fun filter(text: androidx.compose.ui.text.AnnotatedString): androidx.compose.ui.text.input.TransformedText {
        val output = text.text.toCharArray()
        val styles = mutableListOf<Triple<Int, Int, androidx.compose.ui.text.SpanStyle>>()
        val source = text.text
        val heading = headingPattern
        heading.findAll(source).forEach { match ->
            for (index in match.range) output[index] = '\u200B'
            val size = when (match.groupValues[1].length) { 1 -> 24.sp; 2 -> 20.sp; else -> 18.sp }
            val end = source.indexOf('\n', match.range.last + 1).let { if (it < 0) source.length else it }
            styles += Triple(match.range.last + 1, end, androidx.compose.ui.text.SpanStyle(fontSize = size, fontWeight = FontWeight.Bold))
        }
        val checklist = checklistPattern
        checklist.findAll(source).forEach { match ->
            val markerStart = match.range.first + match.groupValues[1].length
            if (markerStart <= match.range.last) {
                output[markerStart] = if (match.groupValues[2].equals("x", true)) '✓' else '☐'
                for (index in markerStart + 1 until match.range.last) output[index] = '\u200B'
                if (match.range.last > markerStart) {
                    val trailingIndex = match.range.last
                    output[trailingIndex] = if (source[trailingIndex].isWhitespace()) ' ' else '\u200B'
                }
            }
        }
        val bullet = bulletPattern
        bullet.findAll(source).forEach { match ->
            val markerStart = match.range.first + match.groupValues[1].length
            if (markerStart <= match.range.last) {
                output[markerStart] = '•'
                for (index in markerStart + 1 until match.range.last) output[index] = '\u200B'
                if (match.range.last > markerStart) {
                    val trailingIndex = match.range.last
                    output[trailingIndex] = if (source[trailingIndex].isWhitespace()) ' ' else '\u200B'
                }
            }
        }
        boldPattern.findAll(source).forEach { match ->
            for (index in match.range.first until match.range.first + 2) output[index] = '\u200B'
            for (index in match.range.last - 1..match.range.last) output[index] = '\u200B'
            styles += Triple(match.range.first + 2, match.range.last - 1, androidx.compose.ui.text.SpanStyle(fontWeight = FontWeight.Bold))
        }
        underlinePattern.findAll(source).forEach { match ->
            output[match.range.first] = '\u200B'
            output[match.range.first + 1] = '\u200B'
            output[match.range.last - 1] = '\u200B'
            output[match.range.last] = '\u200B'
            if (match.groupValues[1].isNotEmpty()) styles += Triple(match.range.first + 2, match.range.last - 1, androidx.compose.ui.text.SpanStyle(textDecoration = androidx.compose.ui.text.style.TextDecoration.Underline))
        }
        highlightPattern.findAll(source).forEach { match ->
            output[match.range.first] = '\u200B'
            output[match.range.first + 1] = '\u200B'
            output[match.range.last - 1] = '\u200B'
            output[match.range.last] = '\u200B'
            if (match.groupValues[1].isNotEmpty()) styles += Triple(match.range.first + 2, match.range.last - 1, androidx.compose.ui.text.SpanStyle(background = Color(0x55FFE082)))
        }
        accentPattern.findAll(source).forEach { match ->
            output[match.range.first] = '\u200B'
            output[match.range.first + 1] = '\u200B'
            output[match.range.last - 1] = '\u200B'
            output[match.range.last] = '\u200B'
            if (match.groupValues[1].isNotEmpty()) styles += Triple(match.range.first + 2, match.range.last - 1, androidx.compose.ui.text.SpanStyle(color = Color(0xFFB45309)))
        }
        tildeItalicPattern.findAll(source).forEach { match ->
            if (match.range.first in output.indices && match.range.last in output.indices && match.range.last > match.range.first + 1) {
                output[match.range.first] = '\u200B'
                output[match.range.last] = '\u200B'
                styles += Triple(match.range.first + 1, match.range.last, androidx.compose.ui.text.SpanStyle(fontStyle = androidx.compose.ui.text.font.FontStyle.Italic))
            }
        }
        italicPattern.findAll(source).forEach { match ->
            output[match.range.first] = '\u200B'
            output[match.range.last] = '\u200B'
            styles += Triple(match.range.first + 1, match.range.last, androidx.compose.ui.text.SpanStyle(fontStyle = androidx.compose.ui.text.font.FontStyle.Italic))
        }
        codePattern.findAll(source).forEach { match ->
            output[match.range.first] = '\u200B'
            output[match.range.last] = '\u200B'
            styles += Triple(match.range.first + 1, match.range.last, androidx.compose.ui.text.SpanStyle(fontFamily = androidx.compose.ui.text.font.FontFamily.Monospace))
        }
        emptyTildePattern.findAll(source).forEach { match -> for (index in match.range) output[index] = '\u200B' }
        danglingMarkers.findAll(source).forEach { match -> for (index in match.range) output[index] = '\u200B' }
        val builder = androidx.compose.ui.text.AnnotatedString.Builder(String(output))
        styles.forEach { (start, end, style) ->
            if (end > start && start in 0..output.size && end in start..output.size) builder.addStyle(style, start, end)
        }
        return androidx.compose.ui.text.input.TransformedText(builder.toAnnotatedString(), androidx.compose.ui.text.input.OffsetMapping.Identity)
    }
}
