package com.marufallammahim.thoughtsdrafts.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items as gridItems
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.NoteAdd
import androidx.compose.material.icons.filled.CheckBox
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Settings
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
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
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
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.platform.LocalContext
import com.marufallammahim.thoughtsdrafts.BuildConfig
import java.io.File
import java.util.Locale
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import kotlinx.coroutines.launch
import com.marufallammahim.thoughtsdrafts.data.AppPreferences
import com.marufallammahim.thoughtsdrafts.data.BackupFormat
import com.marufallammahim.thoughtsdrafts.data.BackupRestorePreview
import androidx.compose.ui.text.input.PasswordVisualTransformation
import com.marufallammahim.thoughtsdrafts.data.NoteEntity
import com.marufallammahim.thoughtsdrafts.data.ProjectEntity
import com.marufallammahim.thoughtsdrafts.data.TaskEntity
import com.marufallammahim.thoughtsdrafts.media.VoiceMemoPanel
import com.marufallammahim.thoughtsdrafts.ui.components.calmSelectionPop
import com.marufallammahim.thoughtsdrafts.ui.components.paperPress
import com.marufallammahim.thoughtsdrafts.ui.components.dotGridBackground
import com.marufallammahim.thoughtsdrafts.ui.components.maskingTape
import com.marufallammahim.thoughtsdrafts.ui.components.softExtruded
import com.marufallammahim.thoughtsdrafts.ui.components.softRecessed
import com.marufallammahim.thoughtsdrafts.ui.components.tornPaperHeader
import com.marufallammahim.thoughtsdrafts.security.VaultNoteContent
import com.marufallammahim.thoughtsdrafts.ui.theme.LocalThoughtsDraftsColors
import com.marufallammahim.thoughtsdrafts.ui.theme.ThoughtsDraftsColors
import com.marufallammahim.thoughtsdrafts.ui.theme.ThoughtsDraftsType
import java.util.UUID

private enum class Destination(val label: String) {
    HOME("Home"), TODO("To-Do"), CREATE("Create"), PROJECT("Project"), SETTINGS("Settings")
}

@Composable
fun ThoughtsDraftsApp(
    viewModel: NotesViewModel,
    preferences: AppPreferences,
    onPreferencesChange: (AppPreferences) -> Unit,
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
    val notesStatus by viewModel.notesStatus.collectAsStateWithLifecycle()
    val tasksStatus by viewModel.tasksStatus.collectAsStateWithLifecycle()
    val projectsStatus by viewModel.projectsStatus.collectAsStateWithLifecycle()
    val vaultNotes by viewModel.vaultNotes.collectAsStateWithLifecycle()
    val saveableStateHolder = rememberSaveableStateHolder()
    var destination by rememberSaveable { mutableStateOf(Destination.HOME) }
    var query by rememberSaveable { mutableStateOf("") }
    var filter by rememberSaveable { mutableStateOf("All") }
    var editingNoteId by rememberSaveable { mutableStateOf<String?>(null) }
    val editingNote = notes.firstOrNull { it.id == editingNoteId }
    val voiceMemosFlow = remember(editingNoteId) { editingNoteId?.let(viewModel::observeVoiceMemos) }
    val voiceMemos = voiceMemosFlow?.collectAsStateWithLifecycle(initialValue = emptyList())?.value ?: emptyList()
    var editorDirty by rememberSaveable { mutableStateOf(false) }
    var confirmLeaveEditor by rememberSaveable { mutableStateOf(false) }
    LaunchedEffect(query) { viewModel.setSearchQuery(query) }

    val categories = remember(notes) { notes.map { it.category }.distinct().sorted() }
    val filters = when (destination) {
        Destination.HOME -> listOf("All", "Pinned") + categories
        Destination.TODO -> listOf("All", "Open", "Done")
        Destination.CREATE -> listOf("All", "Note", "Idea", "Work", "Code", "Personal")
        Destination.PROJECT -> listOf("All") + categories
        Destination.SETTINGS -> listOf("All", "Appearance", "Privacy", "Storage", "About")
    }
    Surface(color = colors.canvas, modifier = Modifier.fillMaxSize()) {
        Column(Modifier.fillMaxSize().then(if (colors.isAmoled) Modifier else Modifier.dotGridBackground(color = colors.mutedInk.copy(alpha = 0.055f), spacing = 12.dp, radius = 0.5.dp))) {
            Column(Modifier.weight(1f).padding(horizontal = 14.dp).imePadding()) {
                BrandHeader()
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it; if (destination != Destination.HOME) { destination = Destination.HOME; filter = "All" } },
                    modifier = Modifier.fillMaxWidth().height(56.dp).softRecessed(),
                    singleLine = true,
                    placeholder = { Text("Search notes...", color = colors.mutedInk) },
                    shape = RoundedCornerShape(12.dp)
                )
                Spacer(Modifier.height(7.dp))
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(filters) { item ->
                        FilterChip(selected = filter == item, onClick = { filter = item }, modifier = Modifier.calmSelectionPop(filter == item), label = { Text(item, maxLines = 1, color = categoryAccent(item, colors)) })
                    }
                }
                Spacer(Modifier.height(8.dp))
                AnimatedContent(
                    targetState = destination,
                    transitionSpec = {
                        (fadeIn(tween(140)) + slideInHorizontally(tween(170)) { it / 24 }) togetherWith
                            (fadeOut(tween(100)) + slideOutHorizontally(tween(170)) { -it / 24 })
                    },
                    label = "tab-content"
                ) { activeDestination ->
                    saveableStateHolder.SaveableStateProvider(activeDestination.name) {
                    when (activeDestination) {
                        Destination.HOME -> Column {
                            BatchBStatus(notesStatus)
                            HomeContent(
                            hapticsEnabled = preferences.haptics,
                            notes = notes.filter { filter == "All" || (filter == "Pinned" && it.pinned) || it.category == filter },
                            cardTilt = preferences.cardTilt,
                            denseGrid = preferences.denseGrid,
                            onOpen = { editingNoteId = it.id; filter = it.category; destination = Destination.CREATE }
                            )
                        }
                        Destination.TODO -> BatchBTodoContent(
                            tasks = tasks.filter { filter == "All" || (filter == "Open" && !it.completed) || (filter == "Done" && it.completed) },
                            status = tasksStatus,
                            onToggle = { task, checked -> viewModel.setTaskCompleted(task.id, checked) },
                            onSave = { viewModel.saveTask(it) },
                            onDelete = { viewModel.deleteTask(it) }
                        )
                        Destination.CREATE -> BatchBEditorContent(
                            note = editingNote,
                            category = filter.takeIf { it != "All" } ?: editingNote?.category ?: "Note",
                            attachments = voiceMemos,
                            onSave = { viewModel.saveNote(it); editingNoteId = it.id; editorDirty = false; destination = Destination.HOME; filter = "All" },
                            onAutosave = { viewModel.saveNote(it); editingNoteId = it.id },
                            onDelete = { note -> viewModel.deleteNote(note.id); editingNoteId = null; editorDirty = false; destination = Destination.HOME; filter = "All" },
                            onDirty = { editorDirty = it },
                            onAttach = { noteId, path -> viewModel.saveVoiceMemo(noteId, path) },
                            onDeleteAttachment = { viewModel.deleteVoiceMemo(it) },
                            onDiscard = { editorDirty = false; destination = Destination.HOME; filter = "All" }
                        )
                        Destination.PROJECT -> BatchBProjectContent(
                            projects = projects,
                            recent = notes.sortedByDescending { it.updatedAt }.take(8),
                            status = projectsStatus,
                            onCreate = { viewModel.createProject(it) },
                            onRename = { projectId, name -> viewModel.renameProject(projectId, name) },
                            onArchive = { viewModel.archiveProject(it) },
                            onDelete = { viewModel.deleteProject(it) },
                            onOpen = { editingNoteId = it.id; destination = Destination.CREATE; filter = it.category },
                            onOpenVault = { destination = Destination.SETTINGS; filter = "Privacy" }
                        )
                        Destination.SETTINGS -> SettingsContent(preferences, filter, onPreferencesChange, vaultUnlocked, vaultMessage, onVaultUnlock, backupMessage, onBackupExport, onBackupImport, vaultNotes, viewModel::saveVaultNote, viewModel::deleteVaultNote, viewModel::lockVault)
                    }
                    }
                }
            }
            BottomNavigation(destination) {
                if (destination == Destination.CREATE && editorDirty && it != Destination.CREATE) confirmLeaveEditor = true
                else {
                    if (it == Destination.CREATE) editingNoteId = null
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
                confirmButton = { TextButton(onClick = { confirmLeaveEditor = false; editorDirty = false; destination = Destination.HOME; filter = "All" }) { Text("Discard") } },
                dismissButton = { TextButton(onClick = { confirmLeaveEditor = false }) { Text("Keep editing") } }
            )
        }
    }
}

@Composable
private fun BrandHeader() {
    val colors = LocalThoughtsDraftsColors.current
    Box(
        Modifier.fillMaxWidth().padding(top = 22.dp).height(58.dp)
            .tornPaperHeader(paper = colors.paper, ink = colors.ink),
        contentAlignment = Alignment.Center
    ) {
        Text("ThoughtsDrafts", style = ThoughtsDraftsType.Brand, color = colors.ink)
    }
}

@Composable
private fun HomeContent(notes: List<NoteEntity>, cardTilt: Boolean, denseGrid: Boolean, hapticsEnabled: Boolean, onOpen: (NoteEntity) -> Unit) {
    val colors = LocalThoughtsDraftsColors.current
    if (notes.isEmpty()) {
        EmptyState("No notes yet", "Create a note to start collecting your thoughts.")
        return
    }
    LazyVerticalGrid(
        columns = GridCells.Adaptive(minSize = if (denseGrid) 100.dp else 124.dp),
        modifier = Modifier.fillMaxSize(),
        horizontalArrangement = Arrangement.spacedBy(9.dp),
        verticalArrangement = Arrangement.spacedBy(9.dp)
    ) {
        gridItems(notes, key = { it.id }) { note ->
            Column(
                Modifier.animateItem()
                    .rotate(if (!cardTilt) 0f else if (note.title.length % 2 == 0) -.35f else .35f)
                    .background(colors.paper, RoundedCornerShape(4.dp))
                    .border(1.dp, colors.border, RoundedCornerShape(4.dp))
                    .softExtruded()
                    .then(if (note.pinned && !colors.isAmoled) Modifier.maskingTape(color = colors.mustard.copy(alpha = 0.58f)) else Modifier)
                    .paperPress(hapticsEnabled = hapticsEnabled, onClick = { onOpen(note) })
                    .padding(start = 10.dp, top = if (note.pinned) 18.dp else 10.dp, end = 10.dp, bottom = 10.dp)
                    .height(112.dp),
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                Column {
                    Text(note.title, fontWeight = FontWeight.Bold, color = colors.ink, maxLines = 2, overflow = TextOverflow.Ellipsis)
                    Spacer(Modifier.height(4.dp))
                    Text(note.body, color = colors.mutedInk, maxLines = 3, overflow = TextOverflow.Ellipsis)
                    if (note.tags.isNotBlank()) Text(note.tags, color = colors.mutedInk, style = MaterialTheme.typography.labelSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(note.category, color = categoryAccent(note.category, colors), style = MaterialTheme.typography.labelSmall)
                    if (note.pinned) {
                        Spacer(Modifier.width(5.dp))
                        Text("Pinned", color = colors.coral, style = MaterialTheme.typography.labelSmall)
                    }
                }
                Text(java.text.DateFormat.getDateInstance().format(java.util.Date(note.updatedAt)), color = colors.mutedInk, style = MaterialTheme.typography.labelSmall)
                }
            }
        }
    }
}

@Composable
private fun TodoContent(tasks: List<TaskEntity>, onToggle: (TaskEntity, Boolean) -> Unit, onAdd: (String, Int) -> Unit) {
    val colors = LocalThoughtsDraftsColors.current
    var title by remember { mutableStateOf("") }
    var priority by remember { mutableStateOf(1) }
    Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(7.dp), verticalAlignment = Alignment.CenterVertically) {
            OutlinedTextField(value = title, onValueChange = { title = it }, modifier = Modifier.weight(1f), singleLine = true, label = { Text("New task") })
            Button(onClick = { onAdd(title.trim(), priority); title = "" }, enabled = title.isNotBlank()) { Text("Add") }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
            Text("Priority", color = colors.mutedInk)
            (0..3).forEach { value -> FilterChip(selected = priority == value, onClick = { priority = value }, modifier = Modifier.calmSelectionPop(priority == value), label = { Text("P$value") }) }
        }
        if (tasks.isEmpty()) {
            EmptyState("No tasks", "Add a task above to keep track of what needs doing.")
        } else {
            LazyColumn(verticalArrangement = Arrangement.spacedBy(7.dp)) {
                items(tasks, key = { it.id }) { task ->
                    val taskAlpha by androidx.compose.animation.core.animateFloatAsState(
                        targetValue = if (task.completed) 0.6f else 1f,
                        animationSpec = tween(180),
                        label = "task-completion-alpha"
                    )
                    Row(Modifier.animateItem().graphicsLayer { alpha = taskAlpha }.fillMaxWidth().height(52.dp).background(colors.surface, RoundedCornerShape(5.dp)).softExtruded().padding(horizontal = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                        Checkbox(checked = task.completed, onCheckedChange = { onToggle(task, it) })
                        Text(task.title, Modifier.weight(1f), color = colors.ink, maxLines = 1, overflow = TextOverflow.Ellipsis,
                            textDecoration = if (task.completed) androidx.compose.ui.text.style.TextDecoration.LineThrough else androidx.compose.ui.text.style.TextDecoration.None)
                        Text("P" + task.priority, color = colors.mutedInk, style = MaterialTheme.typography.labelSmall)
                    }
                }
            }
        }
    }
}

@Composable
private fun EditorContent(
    note: NoteEntity?,
    category: String,
    onSave: (NoteEntity) -> Unit,
    onDelete: (NoteEntity) -> Unit,
    onFlagsChange: (Boolean, Boolean) -> Unit
) {
    val colors = LocalThoughtsDraftsColors.current
    var title by remember(note?.id) { mutableStateOf(note?.title.orEmpty()) }
    var body by remember(note?.id) { mutableStateOf(note?.body.orEmpty()) }
    var pinned by remember(note?.id) { mutableStateOf(note?.pinned ?: false) }
    var archived by remember(note?.id) { mutableStateOf(note?.archived ?: false) }
    var showDeleteConfirmation by remember { mutableStateOf(false) }
    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(9.dp)
    ) {
        Column(
            Modifier.fillMaxWidth().background(colors.surface, RoundedCornerShape(5.dp))
                .border(1.dp, colors.border, RoundedCornerShape(5.dp)).softExtruded().padding(12.dp)
        ) {
            Text(category, color = colors.coral, fontWeight = FontWeight.SemiBold)
            if (note != null) {
                PreferenceToggle("Pinned", pinned) { pinned = it; onFlagsChange(pinned, archived) }
                PreferenceToggle("Archived", archived) { archived = it; onFlagsChange(pinned, archived) }
            }
            OutlinedTextField(value = title, onValueChange = { title = it }, modifier = Modifier.fillMaxWidth(), singleLine = true, label = { Text("Title") })
            Spacer(Modifier.height(8.dp))
            OutlinedTextField(
                value = body,
                onValueChange = { body = it },
                modifier = Modifier.fillMaxWidth().heightIn(min = 140.dp, max = 320.dp),
                minLines = 4,
                maxLines = 10,
                label = { Text("Write your thought...") }
            )
        }
        VoiceMemoPanel()
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Button(
                onClick = {
                    val now = System.currentTimeMillis()
                    onSave(NoteEntity(
                        id = note?.id ?: UUID.randomUUID().toString(),
                        title = title.trim().ifEmpty { "Untitled" },
                        body = body,
                        category = category,
                        projectId = note?.projectId,
                        pinned = pinned,
                        archived = archived,
                        createdAt = note?.createdAt ?: now,
                        updatedAt = now
                    ))
                },
                modifier = Modifier.weight(1f),
                enabled = title.isNotBlank() || body.isNotBlank()
            ) { Text("Save note") }
            if (note != null) TextButton(onClick = { showDeleteConfirmation = true }) { Text("Delete") }
        }
    }
    if (showDeleteConfirmation && note != null) {
        AlertDialog(
            onDismissRequest = { showDeleteConfirmation = false },
            title = { Text("Delete this note?") },
            text = { Text("This note will be permanently removed from your device.") },
            confirmButton = {
                TextButton(onClick = {
                    showDeleteConfirmation = false
                    onDelete(note)
                }) { Text("Delete") }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteConfirmation = false }) { Text("Cancel") }
            }
        )
    }
}

@Composable
private fun ProjectContent(notes: List<NoteEntity>, onSelectCategory: (String) -> Unit) {
    val colors = LocalThoughtsDraftsColors.current
    val groups = notes.groupBy { it.category }.toSortedMap().entries.toList()
    if (groups.isEmpty()) {
        EmptyState("No project groups", "Assign categories to notes to organize them here.")
        return
    }
    LazyVerticalGrid(
        columns = GridCells.Fixed(2),
        modifier = Modifier.fillMaxSize(),
        horizontalArrangement = Arrangement.spacedBy(9.dp),
        verticalArrangement = Arrangement.spacedBy(9.dp)
    ) {
        gridItems(groups, key = { it.key }) { group ->
            Column(
                Modifier.animateItem().fillMaxWidth().height(92.dp).background(colors.paper, RoundedCornerShape(5.dp))
                     .border(1.dp, categoryAccent(group.key, colors).copy(alpha = 0.78f), RoundedCornerShape(5.dp)).softExtruded()
                    .clickable { onSelectCategory(group.key) }.padding(10.dp),
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                Text(group.key, color = categoryAccent(group.key, colors), fontWeight = FontWeight.Bold)
                Text(group.value.size.toString() + " notes", color = colors.mutedInk, style = MaterialTheme.typography.labelSmall)
            }
        }
    }
}

@Composable
private fun SettingsContent(
    preferences: AppPreferences, section: String, onChange: (AppPreferences) -> Unit,
    vaultUnlocked: Boolean, vaultMessage: String?, onVaultUnlock: () -> Unit,
    backupMessage: String?, onBackupExport: (BackupFormat, String?) -> Unit, onBackupImport: (BackupFormat, String?) -> Unit,
    vaultNotes: List<VaultNoteContent>, onVaultSave: suspend (String) -> Unit,
    onVaultDelete: suspend (String) -> Unit, onVaultLock: () -> Unit
) {
    val context = LocalContext.current
    var encryptedAction by remember { mutableStateOf<Pair<BackupFormat, Boolean>?>(null) }
    var backupPassphrase by rememberSaveable { mutableStateOf("") }
    val databaseBytes = remember(context) {
        val database = context.getDatabasePath("thoughtsdrafts.db")
        listOf(database, File(database.path + "-wal"), File(database.path + "-shm"))
            .sumOf { if (it.isFile) it.length() else 0L }
    }
    val voiceMemoBytes = remember(context) {
        File(context.filesDir, "voice-memos").takeIf { it.exists() }
            ?.walkTopDown()?.filter { it.isFile }?.sumOf { it.length() } ?: 0L
    }
    Box {
    LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        if (section == "All" || section == "Appearance") item {
            SettingsPanel("Appearance") {
                Text("Theme", fontWeight = FontWeight.SemiBold)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf("LIGHT" to "Light", "PAPER" to "Paper", "AMOLED" to "AMOLED").forEach { (value, label) ->
                        FilterChip(selected = preferences.theme == value, onClick = { onChange(preferences.copy(theme = value)) }, label = { Text(label) })
                    }
                }
                PreferenceToggle("Card tilt", preferences.cardTilt) { onChange(preferences.copy(cardTilt = it)) }
                PreferenceToggle("Dense grid", preferences.denseGrid) { onChange(preferences.copy(denseGrid = it)) }
            }
        }
        if (section == "All" || section == "Privacy") item {
            SettingsPanel("Privacy & Vault") {
                PreferenceToggle("Hide previews (secure screen)", preferences.hidePreviews) { onChange(preferences.copy(hidePreviews = it)) }
                Text("Vault auto-lock")
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf(0 to "Immediate", 1 to "1 min", 5 to "5 min").forEach { (minutes, label) ->
                        FilterChip(selected = preferences.autoLockMinutes == minutes,
                            onClick = { onChange(preferences.copy(autoLockMinutes = minutes)) },
                            label = { Text(label) })
                    }
                }
                if (vaultUnlocked) {
                    Text("Vault unlocked · encrypted notes stay on this device.")
                    TextButton(onClick = onVaultLock) { Text("Lock Vault") }
                    AnimatedVisibility(
                        visible = true,
                        enter = expandVertically(tween(220)) + fadeIn(tween(180)),
                        exit = shrinkVertically(tween(0)) + fadeOut(tween(0))
                    ) { VaultNotesPanel(vaultNotes, onVaultSave, onVaultDelete) }
                } else {
                    Text("Vault is locked. Authenticate to view or create private notes.")
                    Button(onClick = onVaultUnlock) { Text("Unlock Vault") }
                }
                vaultMessage?.let { Text(it, color = MaterialTheme.colorScheme.error) }
            }
        }
        if (section == "All" || section == "Storage") item {
            SettingsPanel("Search & storage") {
                Text("Database: ${formatStorageSize(databaseBytes)}")
                Text("Voice memos: ${formatStorageSize(voiceMemoBytes)}")
                Text("Room FTS4 search is active. Notes and tasks are stored locally on this device.")
                Text("Export backup")
                Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                    TextButton(onClick = { onBackupExport(BackupFormat.MARKDOWN, null) }) { Text("Markdown") }
                    TextButton(onClick = { onBackupExport(BackupFormat.JSON, null) }) { Text("JSON") }
                    TextButton(onClick = { onBackupExport(BackupFormat.ZIP, null) }) { Text("ZIP") }
                }
                Text("Restore backup")
                Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                    TextButton(onClick = { onBackupImport(BackupFormat.MARKDOWN, null) }) { Text("Markdown") }
                    TextButton(onClick = { onBackupImport(BackupFormat.JSON, null) }) { Text("JSON") }
                    TextButton(onClick = { onBackupImport(BackupFormat.ZIP, null) }) { Text("ZIP") }
                }
                TextButton(onClick = { encryptedAction = BackupFormat.JSON to true; backupPassphrase = "" }) { Text("Export encrypted JSON…") }
                TextButton(onClick = { encryptedAction = BackupFormat.JSON to false; backupPassphrase = "" }) { Text("Restore encrypted JSON…") }
                Text("Vault policy: Vault notes/ciphertext are excluded from every backup. Only ordinary notes and tasks are included.")
                backupMessage?.let { Text(it, color = if (it.contains("failed", true)) MaterialTheme.colorScheme.error else LocalThoughtsDraftsColors.current.mutedInk) }
            }
        }
        if (section == "All" || section == "About") item {
            SettingsPanel("About ThoughtsDrafts") {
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
                        OutlinedTextField(value = backupPassphrase, onValueChange = { backupPassphrase = it },
                            singleLine = true, label = { Text("Backup passphrase") },
                            visualTransformation = PasswordVisualTransformation())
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
    onSave: suspend (String) -> Unit,
    onDelete: suspend (String) -> Unit
) {
    val colors = LocalThoughtsDraftsColors.current
    val scope = androidx.compose.runtime.rememberCoroutineScope()
    var draft by remember { mutableStateOf("") }
    var message by remember { mutableStateOf<String?>(null) }
    var pendingVaultDelete by remember { mutableStateOf<VaultNoteContent?>(null) }

    Column(verticalArrangement = Arrangement.spacedBy(7.dp)) {
        OutlinedTextField(
            value = draft,
            onValueChange = { draft = it; message = null },
            modifier = Modifier.fillMaxWidth(),
            label = { Text("Private note") },
            placeholder = { Text("Write something only you can unlock...") },
            minLines = 3,
            maxLines = 5
        )
        Button(
            onClick = {
                val content = draft.trim()
                scope.launch {
                    try {
                        onSave(content)
                        draft = ""
                        message = "Encrypted note saved."
                    } catch (error: Exception) {
                        message = error.message ?: "Vault note could not be saved."
                    }
                }
            },
            enabled = draft.isNotBlank()
        ) { Text("Save encrypted note") }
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

private fun categoryAccent(category: String, colors: ThoughtsDraftsColors): Color =
    when {
        category.contains("vault", ignoreCase = true) || category.contains("private", ignoreCase = true) ||
            category.contains("code", ignoreCase = true) -> if (colors.isAmoled) colors.teal else colors.vault
        category.contains("work", ignoreCase = true) || category.contains("study", ignoreCase = true) ||
            category.contains("task", ignoreCase = true) -> colors.mustard
        category.contains("idea", ignoreCase = true) || category.contains("personal", ignoreCase = true) ||
            category.contains("life", ignoreCase = true) -> colors.teal
        else -> colors.coral
    }

@Composable
private fun SettingsPanel(title: String, content: @Composable () -> Unit) {
    val colors = LocalThoughtsDraftsColors.current
    Column(
        Modifier.fillMaxWidth().background(colors.surface, RoundedCornerShape(5.dp))
            .border(1.dp, colors.border, RoundedCornerShape(5.dp)).softExtruded().padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(7.dp)
    ) {
        Text(title, color = colors.ink, fontWeight = FontWeight.Bold)
        content()
    }
}

@Composable
private fun PreferenceToggle(label: String, checked: Boolean, onChecked: (Boolean) -> Unit) {
    val colors = LocalThoughtsDraftsColors.current
    Row(Modifier.fillMaxWidth().height(48.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(label, Modifier.weight(1f), color = colors.ink)
        Switch(checked = checked, onCheckedChange = onChecked)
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
private fun BottomNavigation(selected: Destination, onSelect: (Destination) -> Unit) {
    val colors = LocalThoughtsDraftsColors.current
    NavigationBar(containerColor = colors.surface, windowInsets = WindowInsets.navigationBars) {
        Destination.entries.forEach { destination ->
            NavigationBarItem(
                selected = selected == destination,
                onClick = { onSelect(destination) },
                icon = {
                    val selectedScale by androidx.compose.animation.core.animateFloatAsState(
                        targetValue = if (selected == destination) 1.08f else 1f,
                        animationSpec = androidx.compose.animation.core.spring(
                            dampingRatio = androidx.compose.animation.core.Spring.DampingRatioMediumBouncy,
                            stiffness = androidx.compose.animation.core.Spring.StiffnessMedium
                        ),
                        label = "navigation-icon-scale"
                    )
                    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Box(Modifier.graphicsLayer { scaleX = selectedScale; scaleY = selectedScale }) {
                            when (destination) {
                                Destination.HOME -> Icon(Icons.Default.Home, contentDescription = "Home")
                                Destination.TODO -> Icon(Icons.Default.CheckBox, contentDescription = "To-Do")
                                Destination.CREATE -> Icon(Icons.AutoMirrored.Filled.NoteAdd, contentDescription = "Create")
                                Destination.PROJECT -> Icon(Icons.Default.Folder, contentDescription = "Project")
                                Destination.SETTINGS -> Icon(Icons.Default.Settings, contentDescription = "Settings")
                            }
                        }
                        Box(
                            Modifier.width(if (selected == destination) 18.dp else 0.dp)
                                .height(3.dp)
                                .background(if (selected == destination) colors.mustard else Color.Transparent, CircleShape)
                        )
                    }
                },
                label = { Text(destination.label) },
                alwaysShowLabel = true
            )
        }
    }
}
