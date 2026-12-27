package com.marufallammahim.thoughtsdrafts.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.selection.toggleable
import androidx.compose.ui.semantics.Role
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items as gridItems
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckBox
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.rounded.Close
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.expandVertically
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.togetherWith
import androidx.compose.animation.core.tween
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.Backup
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.platform.LocalContext
import com.marufallammahim.thoughtsdrafts.BuildConfig
import java.io.File
import java.util.Locale
import java.util.UUID
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import kotlinx.coroutines.launch
import kotlinx.coroutines.delay
import com.marufallammahim.thoughtsdrafts.data.AppPreferences
import com.marufallammahim.thoughtsdrafts.data.BackupFormat
import com.marufallammahim.thoughtsdrafts.data.BackupRestorePreview
import androidx.compose.ui.text.input.PasswordVisualTransformation
import com.marufallammahim.thoughtsdrafts.data.NoteEntity
import com.marufallammahim.thoughtsdrafts.data.ProjectEntity
import com.marufallammahim.thoughtsdrafts.data.TaskEntity
import com.marufallammahim.thoughtsdrafts.media.VoiceMemoPanel
import com.marufallammahim.thoughtsdrafts.ui.components.MotionSpecs
import com.marufallammahim.thoughtsdrafts.ui.components.calmSelectionPop
import com.marufallammahim.thoughtsdrafts.ui.components.paperPress
import com.marufallammahim.thoughtsdrafts.ui.components.navSelectionScale
import com.marufallammahim.thoughtsdrafts.ui.components.dotGridBackground
import com.marufallammahim.thoughtsdrafts.ui.components.halftoneOverlay
import com.marufallammahim.thoughtsdrafts.ui.components.maskingTape
import com.marufallammahim.thoughtsdrafts.ui.components.TapeAnchor
import com.marufallammahim.thoughtsdrafts.ui.components.PaperPillToggle
import com.marufallammahim.thoughtsdrafts.ui.components.softExtruded
import com.marufallammahim.thoughtsdrafts.ui.components.softRecessed
import com.marufallammahim.thoughtsdrafts.ui.components.tornPaperHeader
import com.marufallammahim.thoughtsdrafts.security.VaultNoteContent
import com.marufallammahim.thoughtsdrafts.ui.theme.LocalThoughtsDraftsColors
import com.marufallammahim.thoughtsdrafts.ui.theme.ThoughtsDraftsColors
import com.marufallammahim.thoughtsdrafts.ui.theme.ThoughtsDraftsType
import com.marufallammahim.thoughtsdrafts.ui.theme.PaperPalette
import java.util.UUID

private enum class Destination(val label: String) {
    HOME("Home"), TODO("To-Do"), CREATE("Create"), PROJECT("Project"), SETTINGS("Settings")
}

@Composable
fun ThoughtsDraftsApp(
    viewModel: NotesViewModel,
    preferences: AppPreferences,
    onPreferencesChange: ((AppPreferences) -> AppPreferences) -> Unit,
    vaultUnlocked: Boolean,
    vaultMessage: String?,
    onVaultUnlock: () -> Unit,
    backupMessage: String?,
    onBackupExport: (BackupFormat, String?) -> Unit,
    onBackupImport: (BackupFormat, String?) -> Unit,
    restorePreview: BackupRestorePreview?,
    onConfirmRestore: () -> Unit,
    onDismissRestore: () -> Unit
) {
    val colors = LocalThoughtsDraftsColors.current
    val notes by viewModel.notes.collectAsStateWithLifecycle()
    val tasks by viewModel.tasks.collectAsStateWithLifecycle()
    val projects by viewModel.projects.collectAsStateWithLifecycle()
    val archivedNotes by viewModel.archivedNotes.collectAsStateWithLifecycle()
    val archivedProjects by viewModel.archivedProjects.collectAsStateWithLifecycle()
    val notesStatus by viewModel.notesStatus.collectAsStateWithLifecycle()
    val tasksStatus by viewModel.tasksStatus.collectAsStateWithLifecycle()
    val projectsStatus by viewModel.projectsStatus.collectAsStateWithLifecycle()
    val vaultNotes by viewModel.vaultNotes.collectAsStateWithLifecycle()
    val saveableStateHolder = rememberSaveableStateHolder()
    var destination by rememberSaveable { mutableStateOf(Destination.HOME) }
    var query by rememberSaveable { mutableStateOf("") }
    var filter by rememberSaveable { mutableStateOf("All") }
    var editingNoteId by rememberSaveable { mutableStateOf<String?>(null) }
    var editorSessionKey by rememberSaveable { mutableStateOf(UUID.randomUUID().toString()) }
    var editorCategory by rememberSaveable { mutableStateOf("Note") }
    var selectedProjectId by rememberSaveable { mutableStateOf<String?>(null) }
    val editingNoteFlow = remember(editingNoteId) { editingNoteId?.let(viewModel::observeNoteById) }
    val editingNote = editingNoteFlow?.collectAsStateWithLifecycle(initialValue = null)?.value
    val voiceMemosFlow = remember(editingNoteId) { editingNoteId?.let(viewModel::observeVoiceMemos) }
    val voiceMemos = voiceMemosFlow?.collectAsStateWithLifecycle(initialValue = emptyList())?.value ?: emptyList()
    var editorDirty by rememberSaveable { mutableStateOf(false) }
    var confirmLeaveEditor by rememberSaveable { mutableStateOf(false) }
    var pendingDestination by rememberSaveable { mutableStateOf(Destination.HOME) }
    LaunchedEffect(query) { delay(150); viewModel.setSearchQuery(query) }
    LaunchedEffect(preferences.ftsEnabled) { viewModel.setFtsEnabled(preferences.ftsEnabled) }

    val categories = remember(notes) { notes.map { it.category }.distinct().sorted() }
    val filters = remember(destination, categories) { when (destination) {
        Destination.HOME -> listOf("All", "Pinned", "Archived") + categories
        Destination.TODO -> listOf("All", "Today", "Urgent", "Work", "Done")
        Destination.CREATE -> listOf("Note", "To-Do", "Code", "Project", "Vault")
        Destination.PROJECT -> listOf("All", "Active", "Paused", "Vault", "Archive")
        Destination.SETTINGS -> listOf("All", "Theme", "Privacy", "Storage", "About")
    } }
    val filteredNotes = remember(notes, archivedNotes, filter) { if (filter == "Archived") archivedNotes else notes.filter { filter == "All" || (filter == "Pinned" && it.pinned) || it.category == filter } }
    val projectNotes = remember(notes, selectedProjectId) { notes.filter { it.projectId == selectedProjectId } }
    val taskDateFormatter = remember { java.text.DateFormat.getDateInstance() }
    val filteredTasks = remember(tasks, filter, taskDateFormatter) {
        val today = taskDateFormatter.format(java.util.Date())
        tasks.filter { task ->
            filter == "All" ||
                (filter == "Today" && task.dueAt?.let { taskDateFormatter.format(java.util.Date(it)) == today } == true) ||
                (filter == "Urgent" && !task.completed && task.priority <= 0) ||
                (filter == "Work" && task.category.equals("Work", true)) ||
                (filter == "Done" && task.completed)
        }
    }
    val recentNotes = remember(notes) { notes.sortedByDescending { it.updatedAt }.take(8) }
    val storageRefreshKey = remember(notes, voiceMemos) { 31 * notes.hashCode() + voiceMemos.hashCode() }
    Surface(color = colors.canvas, modifier = Modifier.fillMaxSize()) {
        Column(Modifier.fillMaxSize().statusBarsPadding().then(if (colors.isAmoled) Modifier else Modifier.dotGridBackground(color = colors.mutedInk.copy(alpha = 0.14f), spacing = 14.dp, radius = 0.85.dp))) {
            Column(Modifier.weight(1f).padding(horizontal = 16.dp).imePadding()) {
                BrandHeader(destination, editorDirty)
                Spacer(Modifier.height(12.dp))
                val searchInteractionSource = remember { MutableInteractionSource() }
                val searchFocused by searchInteractionSource.collectIsFocusedAsState()
                val searchBorderColor by animateColorAsState(if (searchFocused) colors.coral else colors.border, animationSpec = tween(MotionSpecs.SearchMillis), label = "search-focus-border")
                val searchBorderWidth by animateDpAsState(if (searchFocused) 1.75.dp else 1.dp, animationSpec = tween(MotionSpecs.SearchMillis), label = "search-focus-border-width")
                Row(Modifier.fillMaxWidth().height(48.dp)
                    .background(if (colors.isAmoled) colors.surface else Color(0xFFE8E7E2), RoundedCornerShape(12.dp))
                    .softRecessed(cornerRadius = 12.dp).border(searchBorderWidth, searchBorderColor, RoundedCornerShape(12.dp))
                    .padding(start = 12.dp, end = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Outlined.Search, contentDescription = "Search", tint = colors.mutedInk, modifier = Modifier.size(20.dp))
                    BasicTextField(value = query,
                        onValueChange = { query = it; if (destination != Destination.HOME) { destination = Destination.HOME; filter = "All" } },
                        modifier = Modifier.weight(1f).padding(horizontal = 10.dp), singleLine = true,
                        interactionSource = searchInteractionSource,
                        textStyle = ThoughtsDraftsType.Body.copy(fontSize = 15.sp, color = colors.ink),
                        decorationBox = { inner -> Box { if (query.isEmpty()) Text("Search notes...", color = colors.mutedInk, fontSize = 15.sp); inner() } })
                    androidx.compose.animation.AnimatedVisibility(visible = query.isNotEmpty(), enter = fadeIn(tween(120)), exit = fadeOut(tween(120))) {
                        IconButton(onClick = { query = "" }, modifier = Modifier.size(48.dp)) {
                            Icon(Icons.Rounded.Close, contentDescription = "Clear search", tint = colors.ink, modifier = Modifier.size(18.dp))
                        }
                    }
                }
                Spacer(Modifier.height(10.dp))
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(filters) { item ->
                        val selected = if (destination == Destination.CREATE) editorCategory == item else filter == item
                        Box(Modifier.height(36.dp)
                            .background(when { colors.isAmoled && selected -> colors.surface; colors.isAmoled -> colors.canvas; selected -> Color(0xFFEFE6D4); else -> Color(0xFFF3F2ED) }, RoundedCornerShape(50))
                            .border(1.dp, if (colors.isAmoled) (if (selected) colors.ink else colors.border) else if (selected) Color(0xFFCFC5B2) else Color(0xFFD8D6CE), RoundedCornerShape(50))
                            .calmSelectionPop(selected).paperPress(hapticsEnabled = preferences.haptics, onClick = { if (destination == Destination.CREATE) editorCategory = item else filter = item }).padding(horizontal = 14.dp),
                            contentAlignment = Alignment.Center) {
                            Text(item, style = ThoughtsDraftsType.Chip, color = if (colors.isAmoled && !selected) colors.mutedInk else colors.ink, maxLines = 1)
                        }
                    }
                }
                Spacer(Modifier.height(8.dp))
                AnimatedContent(
                    targetState = destination,
                    transitionSpec = {
                        (fadeIn(tween(MotionSpecs.PageMillis)) + slideInHorizontally(tween(MotionSpecs.PageMillis)) { it / MotionSpecs.PageOffsetDivisor }) togetherWith
                            (fadeOut(tween(MotionSpecs.SearchMillis)) + slideOutHorizontally(tween(MotionSpecs.PageMillis)) { -it / MotionSpecs.PageOffsetDivisor })
                    },
                    label = "tab-content"
                ) { activeDestination ->
                    saveableStateHolder.SaveableStateProvider(activeDestination.name) {
                    when (activeDestination) {
                        Destination.HOME -> Column {
                            BatchBStatus(notesStatus)
                            HomeContent(
                            hapticsEnabled = preferences.haptics,
                            notes = filteredNotes,
                            cardTilt = preferences.cardTilt,
                            denseGrid = preferences.denseGrid,
                            archived = filter == "Archived",
                            onOpen = { editingNoteId = it.id; editorCategory = it.category; editorSessionKey = UUID.randomUUID().toString(); destination = Destination.CREATE },
                            onUnarchive = { viewModel.unarchiveNote(it.id) }
                            )
                        }
                        Destination.TODO -> BatchBTodoContent(
                            tasks = filteredTasks,
                            status = tasksStatus,
                            onToggle = { task, checked -> viewModel.setTaskCompleted(task.id, checked) },
                            onSave = { viewModel.saveTask(it) },
                            onDelete = { viewModel.deleteTask(it) }
                        )
                        Destination.CREATE -> BatchBEditorContent(
                            note = editingNote,
                            category = editorCategory,
                            sessionKey = editorSessionKey,
                            projects = projects,
                            attachments = voiceMemos,
                            onSave = { viewModel.saveNote(it); editingNoteId = it.id; editorDirty = false; destination = Destination.HOME; filter = "All" },
                            onAutosave = { viewModel.saveNoteAndWait(it); editingNoteId = it.id },
                            onDelete = { note -> viewModel.deleteNote(note.id); editingNoteId = null; editorDirty = false; destination = Destination.HOME; filter = "All" },
                            onDirty = { editorDirty = it },
                            onAttach = { noteId, path -> viewModel.saveVoiceMemoAndWait(noteId, path) },
                            onDeleteAttachment = { viewModel.deleteVoiceMemo(it) },
                            onDiscard = { editorDirty = false; destination = pendingDestination; pendingDestination = Destination.HOME; filter = "All" }
                        )
                        Destination.PROJECT -> BatchBProjectContent(
                            projects = projects,
                            archivedProjects = archivedProjects,
                            recent = recentNotes,
                            projectNotes = projectNotes,
                            selectedProjectId = selectedProjectId,
                            observeActiveNoteCount = viewModel::observeActiveNoteCount,
                            status = projectsStatus,
                            onCreate = { viewModel.createProject(it) },
                            onRename = { projectId, name -> viewModel.renameProject(projectId, name) },
                            onArchive = { viewModel.archiveProject(it) },
                            onUnarchive = { viewModel.unarchiveProject(it) },
                            onDelete = { viewModel.deleteProject(it) },
                            onSelectProject = { selectedProjectId = it },
                            onClearProject = { selectedProjectId = null },
                            onOpen = { editingNoteId = it.id; editorCategory = it.category; editorSessionKey = UUID.randomUUID().toString(); destination = Destination.CREATE },
                            onOpenVault = { destination = Destination.SETTINGS; filter = "Privacy" },
                            vaultNoteCount = vaultNotes.size,
                            vaultUnlocked = vaultUnlocked
                        )
                        Destination.SETTINGS -> SettingsContent(preferences, filter, onPreferencesChange, vaultUnlocked, vaultMessage, onVaultUnlock, backupMessage, onBackupExport, onBackupImport, vaultNotes, viewModel::saveVaultNote, viewModel::deleteVaultNote, viewModel::lockVault, storageRefreshKey)
                    }
                    }
                }
            }
            BottomNavigation(destination, preferences.haptics) {
                if (destination == Destination.CREATE && editorDirty && it != Destination.CREATE) { pendingDestination = it; confirmLeaveEditor = true }
                else {
                    if (it == Destination.CREATE) { editingNoteId = null; editorCategory = "Note"; editorSessionKey = UUID.randomUUID().toString() }
                    destination = it
                    filter = "All"
                }
            }
            restorePreview?.let { preview ->
                AlertDialog(
                    onDismissRequest = onDismissRestore,
                    title = { Text("Review backup restore") },
                    text = {
                        Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                            Text("Incoming: ${preview.incomingNotes} notes and ${preview.incomingTasks} tasks.")
                            Text("New: ${preview.newNotes} notes and ${preview.newTasks} tasks.")
                            Text("Conflicts to replace: ${preview.noteConflicts} notes and ${preview.taskConflicts} tasks.")
                            Text("Vault notes and ciphertext are excluded from backups.")
                            Text("Applying this restore merges records in one database transaction. Matching IDs are replaced.")
                        }
                    },
                    confirmButton = { TextButton(onClick = onConfirmRestore) { Text("Apply restore") } },
                    dismissButton = { TextButton(onClick = onDismissRestore) { Text("Cancel") } }
                )
            }
            if (confirmLeaveEditor) AlertDialog(
                onDismissRequest = { confirmLeaveEditor = false },
                title = { Text("Discard this draft?") },
                text = { Text("Unsaved editor changes will be lost.") },
                confirmButton = { TextButton(onClick = { confirmLeaveEditor = false; editorDirty = false; destination = pendingDestination; pendingDestination = Destination.HOME; filter = "All" }) { Text("Discard") } },
                dismissButton = { TextButton(onClick = { confirmLeaveEditor = false }) { Text("Keep editing") } }
            )
        }
    }
}

@Composable
private fun BrandHeader(destination: Destination, dirty: Boolean) {
    val colors = LocalThoughtsDraftsColors.current
    Box(Modifier.fillMaxWidth().padding(horizontal = 4.dp).height(if (destination == Destination.CREATE) 78.dp else 62.dp)
        .tornPaperHeader(paper = if (colors.isAmoled) colors.surface else Color(0xFFFAF9F5), ink = colors.ink),
        contentAlignment = Alignment.Center) {
        if (destination == Destination.CREATE) {
            Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text("ThoughtsDrafts", style = ThoughtsDraftsType.Brand, color = colors.ink)
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                    Box(Modifier.size(6.dp).background(if (dirty) colors.coral else Color(0xFF2D9D62), CircleShape))
                    Text(if (dirty) "Unsaved" else "Saved", fontSize = 12.sp, color = colors.mutedInk)
                }
            }
        } else Text("ThoughtsDrafts", style = ThoughtsDraftsType.Brand, color = colors.ink)
        if (destination == Destination.TODO && !colors.isAmoled) {
            Box(Modifier.align(Alignment.TopCenter).padding(top = 1.dp).width(48.dp).height(14.dp).rotate(-2f).background(Color(0x9EE9DFC4)))
        }
        if (destination == Destination.CREATE) {
            if (!colors.isAmoled) Box(Modifier.align(Alignment.TopEnd).padding(top = 1.dp, end = 26.dp).width(44.dp).height(14.dp).rotate(28f).background(Color(0x9EE9DFC4)))

        }
    }
}

@Composable
private fun HomeContent(notes: List<NoteEntity>, cardTilt: Boolean, denseGrid: Boolean, hapticsEnabled: Boolean, archived: Boolean, onOpen: (NoteEntity) -> Unit, onUnarchive: (NoteEntity) -> Unit) {
    val colors = LocalThoughtsDraftsColors.current
    val noteDateFormat = remember { java.text.DateFormat.getDateInstance() }
    if (notes.isEmpty()) {
        EmptyState(if (archived) "No archived notes" else "No notes yet", if (archived) "Archived notes will appear here." else "Create a note to start collecting your thoughts.")
        return
    }
    LazyVerticalGrid(
        columns = GridCells.Fixed(if (denseGrid) 4 else 3),
        modifier = Modifier.fillMaxSize(),
        horizontalArrangement = Arrangement.spacedBy(9.dp),
        verticalArrangement = Arrangement.spacedBy(9.dp)
    ) {
        gridItems(notes, key = { it.id }) { note ->
            var cardPressed by remember(note.id) { mutableStateOf(false) }
            val cardRotation by androidx.compose.animation.core.animateFloatAsState(if (!cardTilt || cardPressed) 0f else if (note.title.length % 2 == 0) -1.2f else 1.2f,
                animationSpec = tween(MotionSpecs.PressMillis), label = "note-card-tilt")
            Column(
                Modifier.animateItem().rotate(cardRotation).softExtruded()
                    .background(notePaperColor(note.category, colors), RoundedCornerShape(4.dp))
                    .border(1.dp, colors.border, RoundedCornerShape(4.dp))
                    .then(if (!colors.isAmoled) Modifier.halftoneOverlay() else Modifier)
                    .then(if (note.pinned && !colors.isAmoled) Modifier.maskingTape(color = colors.mustard.copy(alpha = 0.58f)) else Modifier)
                    .paperPress(hapticsEnabled = hapticsEnabled, onClick = { if (archived) onUnarchive(note) else onOpen(note) }, onPressState = { cardPressed = it })
                    .semantics(mergeDescendants = true) { contentDescription = if (archived) "Unarchive note ${note.title}" else "Open note ${note.title}" }
                    .padding(start = 10.dp, top = if (note.pinned) 18.dp else 10.dp, end = 10.dp, bottom = 10.dp)
                    .height(124.dp),
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                Column {
                    Text(note.title, style = ThoughtsDraftsType.CardTitle, color = colors.ink, maxLines = 2, overflow = TextOverflow.Ellipsis)
                    Spacer(Modifier.height(4.dp))
                    Text(note.body, style = ThoughtsDraftsType.Body, color = colors.ink.copy(alpha = .88f), maxLines = 3, overflow = TextOverflow.Ellipsis)
                    if (note.tags.isNotBlank()) Text(note.tags, color = colors.mutedInk, style = MaterialTheme.typography.labelSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(note.category, color = colors.ink, style = MaterialTheme.typography.labelSmall, modifier = Modifier.background(notePillColor(note.category, colors), RoundedCornerShape(50)).padding(horizontal = 8.dp, vertical = 2.dp))
                    if (note.pinned) {
                        Spacer(Modifier.width(5.dp))
                        Text("Pinned", color = colors.coral, style = MaterialTheme.typography.labelSmall)
                    }
                }
                Text((if (archived) "Unarchive · " else "") + noteDateFormat.format(java.util.Date(note.updatedAt)), color = if (archived) colors.coral else colors.mutedInk, style = MaterialTheme.typography.labelSmall)
                }
            }
        }
    }
}

@Composable
private fun SettingsContent(
    preferences: AppPreferences, section: String, onChange: ((AppPreferences) -> AppPreferences) -> Unit,
    vaultUnlocked: Boolean, vaultMessage: String?, onVaultUnlock: () -> Unit,
    backupMessage: String?, onBackupExport: (BackupFormat, String?) -> Unit, onBackupImport: (BackupFormat, String?) -> Unit,
    vaultNotes: List<VaultNoteContent>, onVaultSave: suspend (String, String?) -> Unit,
    onVaultDelete: suspend (String) -> Unit, onVaultLock: () -> Unit,
    storageRefreshKey: Int
) {
    val context = LocalContext.current
    val colors = LocalThoughtsDraftsColors.current
    var encryptedAction by remember { mutableStateOf<Pair<BackupFormat, Boolean>?>(null) }
    var backupPassphrase by remember { mutableStateOf("") }
    var databaseBytes by remember { mutableStateOf(0L) }
    var voiceMemoBytes by remember { mutableStateOf(0L) }
    LaunchedEffect(context, section, storageRefreshKey) {
        if (section == "All" || section == "Storage") {
            val sizes = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
                val database = context.getDatabasePath("thoughtsdrafts.db")
                val dbSize = listOf(database, File(database.path + "-wal"), File(database.path + "-shm")).sumOf { if (it.isFile) it.length() else 0L }
                val memoSize = File(context.filesDir, "voice-memos").takeIf { it.exists() }?.walkTopDown()?.filter { it.isFile }?.sumOf { it.length() } ?: 0L
                dbSize to memoSize
            }
            databaseBytes = sizes.first
            voiceMemoBytes = sizes.second
        }
    }
    Box {
    LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        if (section == "All" || section == "Theme" || section == "Appearance") item {
            SettingsPanel("Appearance") {
                Text("Theme", fontWeight = FontWeight.SemiBold)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    ThemeSegmentedBar(preferences.theme, preferences.haptics) { onChange { current -> current.copy(theme = it) } }
                }
                PreferenceToggle("Card tilt", preferences.cardTilt) { onChange { current -> current.copy(cardTilt = it) } }
                PreferenceToggle("Dense grid", preferences.denseGrid) { onChange { current -> current.copy(denseGrid = it) } }
                PreferenceToggle("Haptics", preferences.haptics) { onChange { current -> current.copy(haptics = it) } }
            }
        }
        if (section == "All" || section == "Privacy") item {
            SettingsPanel("Privacy & Vault") {
                PreferenceToggle("Hide previews (secure screen)", preferences.hidePreviews) { onChange { current -> current.copy(hidePreviews = it) } }
                PreferenceToggle("Require device authentication to unlock Vault", preferences.biometricLock) { onChange { current -> current.copy(biometricLock = it) } }
                Text("Vault auto-lock")
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf(0 to "Immediate", 1 to "1 min", 5 to "5 min").forEach { (minutes, label) ->
                        PaperShellChip(label, preferences.autoLockMinutes == minutes) { onChange { current -> current.copy(autoLockMinutes = minutes) } }
                    }
                }
                if (!vaultUnlocked) {
                    Text("Vault is locked. Authenticate to view or create private notes.")
                    Button(onClick = onVaultUnlock, modifier = Modifier.heightIn(min = 48.dp)) { Text("Unlock Vault") }
                } else {
                    Text("Vault unlocked · encrypted notes stay on this device.")
                    TextButton(onClick = onVaultLock, modifier = Modifier.heightIn(min = 48.dp)) { Text("Lock Vault") }
                }
                AnimatedVisibility(visible = vaultUnlocked,
                    enter = expandVertically(tween(MotionSpecs.VaultRevealMillis)) + fadeIn(tween(MotionSpecs.VaultRevealMillis)),
                    exit = shrinkVertically(tween(MotionSpecs.SecurityHideMillis)) + fadeOut(tween(0))
                ) { VaultNotesPanel(vaultNotes, onVaultSave, onVaultDelete) }
                vaultMessage?.let { Text(it, color = MaterialTheme.colorScheme.error) }
            }
        }
        if (section == "All" || section == "Storage") item {
            SettingsPanel("Offline & Backup") {
                Text("Database: ${formatStorageSize(databaseBytes)}")
                Text("Voice memos: ${formatStorageSize(voiceMemoBytes)}")
                PreferenceToggle("Fast full-text search (FTS4)", preferences.ftsEnabled) { onChange { current -> current.copy(ftsEnabled = it) } }
                Text(if (preferences.ftsEnabled) "Room FTS4 search is active." else "Standard SQL search is active.") 
                Text("Notes and tasks are stored locally on this device.")
                Text("Export backup")
                Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    PaperShellChip("Markdown", false) { onBackupExport(BackupFormat.MARKDOWN, null) }
                    PaperShellChip("JSON", false) { onBackupExport(BackupFormat.JSON, null) }
                    PaperShellChip("ZIP", false) { onBackupExport(BackupFormat.ZIP, null) }
                }
                Text("Restore backup")
                Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    PaperShellChip("Markdown", false) { onBackupImport(BackupFormat.MARKDOWN, null) }
                    PaperShellChip("JSON", false) { onBackupImport(BackupFormat.JSON, null) }
                    PaperShellChip("ZIP", false) { onBackupImport(BackupFormat.ZIP, null) }
                }
                Text("Encrypted export")
                Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf(BackupFormat.MARKDOWN, BackupFormat.JSON, BackupFormat.ZIP).forEach { format ->
                        PaperShellChip(format.name, false) { encryptedAction = format to true; backupPassphrase = "" }
                    }
                }
                Text("Encrypted restore")
                Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf(BackupFormat.MARKDOWN, BackupFormat.JSON, BackupFormat.ZIP).forEach { format ->
                        PaperShellChip(format.name, false) { encryptedAction = format to false; backupPassphrase = "" }
                    }
                }
                Text("Vault notes/ciphertext are excluded from every backup. Voice memo audio files remain on this device and are not included in single-file backups.")
                backupMessage?.let { Text(it, color = if (it.contains("failed", true)) MaterialTheme.colorScheme.error else LocalThoughtsDraftsColors.current.mutedInk) }
            }
        }
        if (section == "All" || section == "About") item {
            SettingsPanel("System") {
                Text("Version ${BuildConfig.VERSION_NAME}")
                Text("Build ${BuildConfig.VERSION_CODE}")
                Text("Stored locally on this device.")
            }
        }
    }
            encryptedAction?.let { (format, exporting) ->
            AlertDialog(
                onDismissRequest = { encryptedAction = null; backupPassphrase = "" },
                title = { Text(if (exporting) "Encrypt backup" else "Unlock encrypted backup") },
                text = {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text("Use at least 8 characters. This passphrase cannot be recovered.")
                        BasicTextField(value = backupPassphrase, onValueChange = { backupPassphrase = it }, modifier = Modifier.fillMaxWidth().background(colors.surface, RoundedCornerShape(8.dp)).padding(10.dp), singleLine = true, textStyle = ThoughtsDraftsType.Body.copy(color = colors.ink), visualTransformation = PasswordVisualTransformation(), decorationBox = { inner -> Box { if (backupPassphrase.isEmpty()) Text("Backup passphrase", color = colors.mutedInk); inner() } })
                    }
                },
                confirmButton = {
                    TextButton(enabled = backupPassphrase.length >= 8, onClick = {
                        val passphrase = backupPassphrase
                        encryptedAction = null
                        backupPassphrase = ""
                        if (exporting) onBackupExport(format, passphrase) else onBackupImport(format, passphrase)
                    }) { Text(if (exporting) "Continue" else "Choose backup") }
                },
                dismissButton = { TextButton(onClick = { encryptedAction = null; backupPassphrase = "" }) { Text("Cancel") } }
            )
        }
    }
}

private fun formatStorageSize(bytes: Long): String = when {
    bytes < 1024L -> "$bytes B"
    bytes < 1024L * 1024L -> String.format(Locale.getDefault(), "%.1f KB", bytes / 1024.0)
    else -> String.format(Locale.getDefault(), "%.1f MB", bytes / (1024.0 * 1024.0))
}

@Composable
private fun VaultNotesPanel(
    notes: List<VaultNoteContent>,
    onSave: suspend (String, String?) -> Unit,
    onDelete: suspend (String) -> Unit
) {
    val colors = LocalThoughtsDraftsColors.current
    val scope = androidx.compose.runtime.rememberCoroutineScope()
    var draft by remember { mutableStateOf("") }
    var editingVaultId by remember { mutableStateOf<String?>(null) }
    var message by remember { mutableStateOf<String?>(null) }
    var pendingVaultDelete by remember { mutableStateOf<VaultNoteContent?>(null) }

    Column(verticalArrangement = Arrangement.spacedBy(7.dp)) {
        BasicTextField(value = draft, onValueChange = { draft = it; message = null }, modifier = Modifier.fillMaxWidth().heightIn(min = 100.dp).background(colors.surface, RoundedCornerShape(8.dp)).padding(10.dp), textStyle = ThoughtsDraftsType.Body.copy(color = colors.ink), decorationBox = { inner -> Column { if (draft.isEmpty()) Text("Write something only you can unlock...", color = colors.mutedInk); inner() } })
        Button(
            onClick = {
                val content = draft.trim()
                scope.launch {
                    try {
                        val updating = editingVaultId != null
                        onSave(content, editingVaultId)
                        draft = ""
                        editingVaultId = null
                        message = if (updating) "Encrypted note updated." else "Encrypted note saved."
                    } catch (error: Exception) {
                        message = error.message ?: "Vault note could not be saved."
                    }
                }
            },
            enabled = draft.isNotBlank()
        ) { Text(if (editingVaultId == null) "Save encrypted note" else "Update encrypted note") }
        message?.let { Text(it, color = colors.mutedInk) }

        if (notes.isEmpty()) {
            Text("No Vault notes yet.", color = colors.mutedInk)
        } else {
            notes.forEach { note ->
                Column(
                    Modifier.fillMaxWidth()
                        .background(colors.vault.copy(alpha = if (colors.isAmoled) 0.42f else 0.10f), RoundedCornerShape(4.dp))
                        .border(1.dp, colors.vault.copy(alpha = 0.55f), RoundedCornerShape(4.dp))
                        .padding(10.dp),
                    verticalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Text(note.content ?: (note.error ?: "Encrypted note unavailable"), color = colors.ink)
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                        if (note.content != null) TextButton(onClick = { draft = note.content; editingVaultId = note.id; message = null }) { Text("Edit", color = colors.ink) }
                        TextButton(onClick = { pendingVaultDelete = note }) {
                            Text("Delete", color = colors.coral)
                        }
                    }
                }
            }
        }
    }
    pendingVaultDelete?.let { note ->
        AlertDialog(
            onDismissRequest = { pendingVaultDelete = null },
            title = { Text("Delete this Vault note?") },
            text = { Text("The encrypted note will be permanently removed from this device.") },
            confirmButton = {
                TextButton(onClick = {
                    pendingVaultDelete = null
                    scope.launch {
                        try {
                            onDelete(note.id)
                            message = "Vault note deleted."
                        } catch (error: Exception) {
                            message = error.message ?: "Vault note could not be deleted."
                        }
                    }
                }) { Text("Delete") }
            },
            dismissButton = {
                TextButton(onClick = { pendingVaultDelete = null }) { Text("Cancel") }
            }
        )
    }
}

@Composable
private fun SettingsPanel(title: String, content: @Composable () -> Unit) {
    val colors = LocalThoughtsDraftsColors.current
    val tint = when {
        title.contains("Appearance", true) -> colors.mustard
        title.contains("Privacy", true) -> colors.teal
        title.contains("storage", true) || title.contains("Backup", true) -> colors.coral
        else -> colors.paper
    }
    val titleIcon = when {
        title.contains("Appearance", true) -> Icons.Outlined.Palette
        title.contains("Privacy", true) -> Icons.Outlined.Lock
        title.contains("Backup", true) || title.contains("Offline", true) -> Icons.Outlined.Backup
        else -> Icons.Outlined.Info
    }
    Column(Modifier.fillMaxWidth().softExtruded(cornerRadius = 3.dp)
        .background(if (colors.isAmoled) colors.paper else tint, RoundedCornerShape(3.dp))
        .border(1.dp, colors.border.copy(alpha = if (colors.isAmoled) 1f else .18f), RoundedCornerShape(3.dp))
        .then(if (colors.isAmoled) Modifier else Modifier.maskingTape(widthFraction = .18f, angleDegrees = -24f, anchor = TapeAnchor.TopStart).maskingTape(widthFraction = .16f, angleDegrees = 22f, anchor = TapeAnchor.TopEnd))
        .padding(12.dp), verticalArrangement = Arrangement.spacedBy(7.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Icon(titleIcon, contentDescription = null, tint = colors.ink, modifier = Modifier.size(20.dp))
            Text(title, color = if (colors.isAmoled) colors.ink else PaperPalette.Ink, fontWeight = FontWeight.Bold)
        }
        content()
    }
}

@Composable
private fun PreferenceToggle(label: String, checked: Boolean, onChecked: (Boolean) -> Unit) {
    val colors = LocalThoughtsDraftsColors.current
    Row(Modifier.fillMaxWidth().heightIn(min = 48.dp).toggleable(value = checked, role = Role.Switch, onValueChange = onChecked), verticalAlignment = Alignment.CenterVertically) {
        Text(label, Modifier.weight(1f), color = colors.ink)
        PaperPillToggle(checked, onChecked)
    }
}


@Composable
private fun PaperShellChip(label: String, selected: Boolean, onClick: () -> Unit) {
    val colors = LocalThoughtsDraftsColors.current
    Box(Modifier.height(36.dp)
        .background(if (colors.isAmoled) (if (selected) colors.surface else colors.canvas) else if (selected) Color(0xFFEFE6D4) else Color(0xFFF3F2ED), RoundedCornerShape(50))
        .border(1.dp, if (colors.isAmoled) (if (selected) colors.ink else colors.border) else if (selected) Color(0xFFCFC5B2) else colors.border, RoundedCornerShape(50))
        .paperPress(onClick = onClick).padding(horizontal = 13.dp), contentAlignment = Alignment.Center) {
        Text(label, color = if (colors.isAmoled && !selected) colors.mutedInk else colors.ink, style = ThoughtsDraftsType.Chip)
    }
}

@Composable
private fun ThemeSegmentedBar(selected: String, hapticsEnabled: Boolean, onSelect: (String) -> Unit) {
    val colors = LocalThoughtsDraftsColors.current
    val options = listOf("LIGHT" to "Light", "PAPER" to "Paper", "AMOLED" to "AMOLED")
    val index = options.indexOfFirst { it.first == selected }.coerceAtLeast(0)
    BoxWithConstraints(Modifier.fillMaxWidth().height(40.dp)
        .background(if (colors.isAmoled) colors.canvas else Color(0xFFF3F2ED), RoundedCornerShape(50))
        .border(1.dp, colors.border, RoundedCornerShape(50)).padding(3.dp)) {
        val segmentWidth = maxWidth / 3
        val thumbOffset by animateDpAsState(segmentWidth * index, animationSpec = tween(MotionSpecs.ChipMillis), label = "theme-segment-slide")
        Box(Modifier.offset(x = thumbOffset).width(segmentWidth).fillMaxHeight()
            .background(if (colors.isAmoled) colors.surface else Color(0xFFEFE6D4), RoundedCornerShape(50))
            .border(1.dp, if (colors.isAmoled) colors.ink else Color(0xFFCFC5B2), RoundedCornerShape(50)))
        Row(Modifier.fillMaxSize()) {
            options.forEach { (value, label) ->
                Box(Modifier.weight(1f).fillMaxSize().paperPress(hapticsEnabled = hapticsEnabled, onClick = { onSelect(value) }), contentAlignment = Alignment.Center) {
                    Text(label, color = if (colors.isAmoled && value != selected) colors.mutedInk else colors.ink, style = ThoughtsDraftsType.Chip)
                }
            }
        }
    }
}

@Composable
private fun EmptyState(title: String, message: String) {
    val colors = LocalThoughtsDraftsColors.current
    Column(
        Modifier.fillMaxSize().padding(24.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(title, color = colors.ink, style = MaterialTheme.typography.titleMedium)
        Spacer(Modifier.height(5.dp))
        Text(message, color = colors.mutedInk)
    }
}

@Composable
private fun BottomNavigation(selected: Destination, hapticsEnabled: Boolean = true, onSelect: (Destination) -> Unit) {
    val colors = LocalThoughtsDraftsColors.current
    Box(Modifier.fillMaxWidth().background(if (colors.isAmoled) colors.canvas else Color(0xFFEEEDE7)).navigationBarsPadding().height(83.dp)) {
        androidx.compose.foundation.Canvas(Modifier.fillMaxWidth().height(36.dp).offset(y = (-18).dp)) {
            val center = size.width / 2f
            val path = androidx.compose.ui.graphics.Path().apply {
                moveTo(0f, 18.dp.toPx()); lineTo(center - 42.dp.toPx(), 18.dp.toPx())
                quadraticTo(center - 30.dp.toPx(), 18.dp.toPx(), center - 27.dp.toPx(), 8.dp.toPx())
                quadraticTo(center, (-4).dp.toPx(), center + 27.dp.toPx(), 8.dp.toPx())
                quadraticTo(center + 30.dp.toPx(), 18.dp.toPx(), center + 42.dp.toPx(), 18.dp.toPx())
                lineTo(size.width, 18.dp.toPx()); lineTo(size.width, size.height); lineTo(0f, size.height); close()
            }
            drawPath(path, if (colors.isAmoled) colors.canvas else Color(0xFFEEEDE7))
            if (!colors.isAmoled) drawPath(path, Color(0xFFD0CEC5), style = androidx.compose.ui.graphics.drawscope.Stroke(1.dp.toPx()))
        }
        Row(Modifier.fillMaxWidth().height(66.dp).align(Alignment.BottomCenter).padding(horizontal = 4.dp),
            verticalAlignment = Alignment.CenterVertically) {
            val destinations = listOf(Destination.HOME, Destination.TODO, Destination.CREATE, Destination.PROJECT, Destination.SETTINGS)
            destinations.forEach { destination ->
                val active = selected == destination
                if (destination == Destination.CREATE) {
                    Column(Modifier.weight(1f).fillMaxSize().paperPress(hapticsEnabled = hapticsEnabled, onClick = { onSelect(destination) }).padding(top = 35.dp),
                        horizontalAlignment = Alignment.CenterHorizontally) {
                        Text("Create", fontSize = 11.sp, color = colors.ink)
                    }
                } else {
                    Column(Modifier.weight(1f).fillMaxSize().paperPress(hapticsEnabled = hapticsEnabled, onClick = { onSelect(destination) }).padding(top = 7.dp),
                        horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Box(Modifier.width(32.dp).height(2.5.dp).background(if (active) colors.ink else Color.Transparent, RoundedCornerShape(50)))
                        val icon = when(destination) {
                            Destination.HOME -> Icons.Filled.Home
                            Destination.TODO -> Icons.Filled.CheckBox
                            Destination.PROJECT -> Icons.Filled.Folder
                            Destination.SETTINGS -> Icons.Filled.Settings
                            Destination.CREATE -> Icons.Filled.Home
                        }
                        Icon(icon, contentDescription = destination.label, tint = if (destination == Destination.SETTINGS && active) colors.teal else colors.ink, modifier = Modifier.size(24.dp).navSelectionScale(active))
                        Text(destination.label, fontSize = 11.sp, fontWeight = if (active) FontWeight.Bold else FontWeight.Normal, color = colors.ink)
                    }
                }
            }
        }
        Box(Modifier.size(52.dp).align(Alignment.TopCenter).softExtruded(cornerRadius = 26.dp)
            .background(colors.coral, CircleShape)
            .paperPress(hapticsEnabled = hapticsEnabled, onClick = { onSelect(Destination.CREATE) }),
            contentAlignment = Alignment.Center) {
            Icon(Icons.Rounded.Add, contentDescription = "Create", tint = Color(0xFF5E281E), modifier = Modifier.size(26.dp))
        }
    }
}
private fun notePaperColor(category: String, colors: ThoughtsDraftsColors): Color = when {
    colors.isAmoled -> colors.paper
    listOf("idea", "reading", "book").any { category.contains(it, true) } -> colors.mustard
    listOf("work", "to-do", "todo", "pitch").any { category.contains(it, true) } -> colors.coral
    listOf("code", "story", "meeting").any { category.contains(it, true) } -> colors.teal
    else -> colors.paper
}
private fun notePillColor(category: String, colors: ThoughtsDraftsColors): Color = if (colors.isAmoled) colors.surface else when {
    category.contains("idea", true) || category.contains("reading", true) -> Color(0xFFDEC06B)
    category.contains("work", true) || category.contains("todo", true) -> Color(0xFFF3B3A5)
    category.contains("code", true) -> Color(0xFF9FC4C6)
    else -> Color(0xFFEAE2CC)
}
