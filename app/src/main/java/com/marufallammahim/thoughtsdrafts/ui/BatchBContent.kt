package com.marufallammahim.thoughtsdrafts.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import com.marufallammahim.thoughtsdrafts.ui.components.FolderTabShape
import com.marufallammahim.thoughtsdrafts.ui.components.maskingTape
import com.marufallammahim.thoughtsdrafts.ui.components.softExtruded
import com.marufallammahim.thoughtsdrafts.ui.components.dotGridBackground
import com.marufallammahim.thoughtsdrafts.ui.components.halftoneOverlay
import com.marufallammahim.thoughtsdrafts.ui.theme.PaperPalette

import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items as gridItems
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.MoreVert
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material3.Icon
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.marufallammahim.thoughtsdrafts.data.NoteEntity
import com.marufallammahim.thoughtsdrafts.data.ProjectEntity
import com.marufallammahim.thoughtsdrafts.data.TaskEntity
import com.marufallammahim.thoughtsdrafts.data.VoiceMemoEntity
import com.marufallammahim.thoughtsdrafts.media.AndroidVoicePlayback
import com.marufallammahim.thoughtsdrafts.media.VoiceMemoPanel
import com.marufallammahim.thoughtsdrafts.ui.theme.LocalThoughtsDraftsColors
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.text.DateFormat
import java.util.Date
import java.util.Calendar
import java.util.UUID

@Composable
fun BatchBStatus(status: ContentStatus) {
    val colors = LocalThoughtsDraftsColors.current
    if (status.loading) Text("Loading…", Modifier.fillMaxWidth().background(colors.surface).padding(8.dp), color = colors.mutedInk)
    status.error?.let { Text(it, Modifier.fillMaxWidth().background(MaterialTheme.colorScheme.errorContainer).padding(8.dp), color = MaterialTheme.colorScheme.onErrorContainer) }
}

@Composable
fun BatchBTodoContent(tasks: List<TaskEntity>, status: ContentStatus, onToggle: (TaskEntity, Boolean) -> Unit, onSave: (TaskEntity) -> Unit, onDelete: (String) -> Unit) {
    val colors = LocalThoughtsDraftsColors.current
    var title by rememberSaveable { mutableStateOf("") }
    var category by rememberSaveable { mutableStateOf("Personal") }
    var priority by rememberSaveable { mutableIntStateOf(1) }
    var dueAt by rememberSaveable { mutableStateOf<Long?>(null) }
    var editing by remember { mutableStateOf<TaskEntity?>(null) }
    var deleting by remember { mutableStateOf<TaskEntity?>(null) }
    var dateDialog by remember { mutableStateOf(false) }
    val todayStartMillis = remember { todayStart() }
    val dateFormatter = remember { DateFormat.getDateInstance() }
    Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(7.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            PaperInput(title, { title = it }, Modifier.weight(1f), "Task title")
            Button(enabled = title.isNotBlank(), onClick = {
                val old = editing
                onSave(TaskEntity(old?.id ?: UUID.randomUUID().toString(), title.trim(), old?.completed ?: false, priority, dueAt, category))
                title = ""; category = "Personal"; priority = 1; dueAt = null; editing = null
            }) { Text(if (editing == null) "Add" else "Save") }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(5.dp), verticalAlignment = Alignment.CenterVertically) {
            (0..3).forEach { p -> PaperChoiceChip("P$p", priority == p) { priority = p } }
            OutlinedButton(onClick = { dateDialog = true }) { Text(dueAt?.let { dateFormatter.format(Date(it)) } ?: "Due date") }
            if (dueAt != null) TextButton(onClick = { dueAt = null }) { Text("Clear") }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            listOf("Personal", "Work", "Study", "Health", "Other").forEach { c -> PaperChoiceChip(c, category == c) { category = c } }
        }
        BatchBStatus(status)
        if (tasks.isEmpty() && !status.loading && status.error == null) Text("No tasks yet. Add one above.", color = colors.mutedInk)
        LazyColumn(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            items(tasks, key = { it.id }) { task ->
                val overdue = !task.completed && task.dueAt?.let { it < todayStartMillis } == true
                Row(Modifier.animateItem().fillMaxWidth().height(52.dp)
                    .background(when { task.completed -> colors.teal; task.priority <= 0 || overdue -> colors.coral; task.priority == 1 -> colors.mustard; else -> colors.paper }, RoundedCornerShape(2.dp))
                    .then(if (!colors.isAmoled) Modifier.maskingTape(widthFraction = .16f, angleDegrees = if (task.id.hashCode() % 2 == 0) -12f else 12f) else Modifier)
                    .softExtruded(cornerRadius = 2.dp).padding(horizontal = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                    PaperCheckbox(task.completed, { onToggle(task, it) }, Modifier.semantics { contentDescription = if (task.completed) "Mark ${task.title} incomplete" else "Mark ${task.title} complete" })
                    Column(Modifier.weight(1f)) {
                        Text(task.title, Modifier.weight(1f), color = colors.ink, maxLines = 1, textDecoration = if (task.completed) TextDecoration.LineThrough else TextDecoration.None)
                        Text(if (task.completed) "Done" else if (overdue) "Overdue" else "P${task.priority}", color = colors.ink, style = MaterialTheme.typography.labelSmall, modifier = Modifier.background(Color.White.copy(alpha = .28f), RoundedCornerShape(6.dp)).padding(horizontal = 8.dp, vertical = 4.dp))
                    }
                    TextButton(onClick = { editing = task; title = task.title; category = task.category; priority = task.priority; dueAt = task.dueAt }) { Text("Edit") }
                    TextButton(onClick = { deleting = task }) { Text("Delete", color = colors.coral) }
                }
            }
        }
    }
    if (dateDialog) {
        val picker = rememberDatePickerState(initialSelectedDateMillis = dueAt)
        DatePickerDialog(onDismissRequest = { dateDialog = false }, confirmButton = { TextButton(onClick = { dueAt = picker.selectedDateMillis; dateDialog = false }) { Text("Set") } }, dismissButton = { TextButton(onClick = { dateDialog = false }) { Text("Cancel") } }) { DatePicker(picker) }
    }
    deleting?.let { task -> AlertDialog(onDismissRequest = { deleting = null }, title = { Text("Delete task?") }, text = { Text("This task will be permanently removed.") }, confirmButton = { TextButton(onClick = { deleting = null; onDelete(task.id) }) { Text("Delete") } }, dismissButton = { TextButton(onClick = { deleting = null }) { Text("Cancel") } }) }
}



@Composable
private fun PaperInput(value: String, onValueChange: (String) -> Unit, modifier: Modifier, hint: String, fontSize: androidx.compose.ui.unit.TextUnit = 14.sp) {
    val colors = LocalThoughtsDraftsColors.current
    BasicTextField(value, onValueChange, modifier.background(if (colors.isAmoled) colors.surface else Color(0xFFF3F2ED), RoundedCornerShape(8.dp)).padding(horizontal = 10.dp, vertical = 9.dp),
        singleLine = true, textStyle = androidx.compose.ui.text.TextStyle(color = colors.ink, fontSize = fontSize),
        decorationBox = { inner -> Box { if (value.isEmpty()) Text(hint, color = colors.mutedInk, fontSize = fontSize); inner() } })
}
@Composable
private fun PaperChoiceChip(label: String, selected: Boolean, onClick: () -> Unit) {
    val colors = LocalThoughtsDraftsColors.current
    Box(Modifier.height(30.dp).background(if (selected) Color(0xFFEFE6D4) else Color(0xFFF3F2ED), RoundedCornerShape(50))
        .border(1.dp, if (selected) Color(0xFFCFC5B2) else colors.border, RoundedCornerShape(50))
        .clickable(onClick = onClick).padding(horizontal = 12.dp), contentAlignment = Alignment.Center) {
        Text(label, color = colors.ink, style = MaterialTheme.typography.labelMedium)
    }
}
@Composable
private fun PaperPillToggle(checked: Boolean, onChecked: (Boolean) -> Unit) {
    val colors = LocalThoughtsDraftsColors.current
    val offset by androidx.compose.animation.core.animateDpAsState(if (checked) 22.dp else 3.dp, animationSpec = androidx.compose.animation.core.spring(), label = "editor-toggle")
    Box(Modifier.size(42.dp, 22.dp).background(if (checked) colors.teal else Color(0xFFB9B29E), RoundedCornerShape(50)).clickable { onChecked(!checked) }, contentAlignment = Alignment.CenterStart) {
        Box(Modifier.padding(start = offset).size(16.dp).background(Color(0xFFFAF9F5), CircleShape))
    }
}

@Composable
private fun PaperCheckbox(checked: Boolean, onChecked: (Boolean) -> Unit, modifier: Modifier = Modifier) {
    val colors = LocalThoughtsDraftsColors.current
    val progress by androidx.compose.animation.core.animateFloatAsState(if (checked) 1f else 0f,
        animationSpec = androidx.compose.animation.core.tween(160), label = "paper-checkbox")
    Canvas(modifier.size(20.dp).clickable { onChecked(!checked) }) {
        drawRoundRect(colors.ink.copy(alpha = .72f), cornerRadius = androidx.compose.ui.geometry.CornerRadius(3.dp.toPx()),
            style = Stroke(width = 1.6.dp.toPx()))
        if (progress > 0f) {
            val path = androidx.compose.ui.graphics.Path().apply {
                moveTo(size.width * .22f, size.height * .52f)
                lineTo(size.width * .43f, size.height * .72f)
                lineTo(size.width * .82f, size.height * .27f)
            }
            drawPath(path, colors.ink, style = Stroke(width = 1.8.dp.toPx(), cap = StrokeCap.Round))
        }
    }
}

private fun todayStart(): Long = Calendar.getInstance().apply {
    set(Calendar.HOUR_OF_DAY, 0); set(Calendar.MINUTE, 0); set(Calendar.SECOND, 0); set(Calendar.MILLISECOND, 0)
}.timeInMillis

@Composable
fun BatchBProjectContent(
    projects: List<ProjectEntity>, archivedProjects: List<ProjectEntity>, recent: List<NoteEntity>,
    projectNotes: List<NoteEntity>, selectedProjectId: String?, observeActiveNoteCount: (String) -> kotlinx.coroutines.flow.Flow<Int>,
    status: ContentStatus, onCreate: (String) -> Unit, onRename: (String, String) -> Unit,
    onArchive: (String) -> Unit, onUnarchive: (String) -> Unit, onDelete: (String) -> Unit,
    onSelectProject: (String) -> Unit, onClearProject: () -> Unit, onOpen: (NoteEntity) -> Unit, onOpenVault: () -> Unit
) {
    val colors = LocalThoughtsDraftsColors.current
    var name by rememberSaveable { mutableStateOf("") }
    var editing by remember { mutableStateOf<ProjectEntity?>(null) }
    var deleting by remember { mutableStateOf<ProjectEntity?>(null) }
    var menuProjectId by remember { mutableStateOf<String?>(null) }
    Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(7.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            PaperInput(name, { name = it }, Modifier.weight(1f), "Project name")
            Button(enabled = name.isNotBlank(), onClick = { val old = editing; if (old == null) onCreate(name) else onRename(old.id, name); name = ""; editing = null }) { Text(if (editing == null) "Create" else "Rename") }
        }
        BatchBStatus(status)
        if (projects.isEmpty() && !status.loading && status.error == null) Text("No projects yet.", color = colors.mutedInk)
        val recentDateFormat = remember { DateFormat.getDateTimeInstance() }
        LazyColumn(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(5.dp)) {
            item {
                LazyVerticalGrid(columns = GridCells.Fixed(3), modifier = Modifier.fillMaxWidth().heightIn(max = 270.dp),
                    userScrollEnabled = false, horizontalArrangement = Arrangement.spacedBy(12.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                    gridItems(projects, key = { it.id }) { p ->
                        val activeCount by observeActiveNoteCount(p.id).collectAsState(initial = 0)
                        val folderColor = if (colors.isAmoled) colors.paper else when (Math.floorMod(p.id.hashCode(), 5)) {
                            0 -> colors.mustard
                            1 -> colors.coral
                            2 -> colors.teal
                            3 -> PaperPalette.WarmIvory
                            else -> PaperPalette.OliveMustard
                        }
                        Box(Modifier.animateItem().fillMaxWidth().height(112.dp)
                            .background(folderColor, FolderTabShape)
                            .then(if (colors.isAmoled) Modifier else Modifier.maskingTape(widthFraction = .22f, angleDegrees = 12f))
                            .softExtruded(cornerRadius = 8.dp).clickable { onSelectProject(p.id) }.padding(start = 9.dp, top = 19.dp, end = 7.dp, bottom = 7.dp)) {
                            Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.SpaceBetween) {
                                Text(p.name, color = colors.ink, fontWeight = FontWeight.Bold, maxLines = 1)
                                Text("• $activeCount notes", color = colors.ink, style = MaterialTheme.typography.labelSmall)
                                Box(Modifier.fillMaxWidth().height(5.dp).background(Color.Black.copy(alpha = .12f), RoundedCornerShape(50))) {
                                    Box(Modifier.fillMaxWidth((activeCount / 20f).coerceIn(.04f, 1f)).height(5.dp).background(colors.ink.copy(alpha = .55f), RoundedCornerShape(50)))
                                }
                            }
                            Box(Modifier.align(Alignment.TopEnd)) {
                                androidx.compose.material3.IconButton(onClick = { menuProjectId = p.id }, modifier = Modifier.size(26.dp)) {
                                    androidx.compose.material3.Icon(Icons.Outlined.MoreVert, contentDescription = "Project actions", tint = colors.ink, modifier = Modifier.size(17.dp))
                                }
                                androidx.compose.material3.DropdownMenu(expanded = menuProjectId == p.id, onDismissRequest = { menuProjectId = null }) {
                                    androidx.compose.material3.DropdownMenuItem(text = { Text("Rename") }, onClick = { menuProjectId = null; editing = p; name = p.name })
                                    androidx.compose.material3.DropdownMenuItem(text = { Text("Archive") }, onClick = { menuProjectId = null; onArchive(p.id) })
                                    androidx.compose.material3.DropdownMenuItem(text = { Text("Delete") }, onClick = { menuProjectId = null; deleting = p })
                                }
                            }
                        }
                    }
                }
            }
            if (archivedProjects.isNotEmpty()) {
                item { Text("Archived projects", color = colors.ink, fontWeight = FontWeight.Bold) }
                items(archivedProjects, key = { "archived-" + it.id }) { p ->
                    Row(Modifier.animateItem().fillMaxWidth().background(colors.paper, RoundedCornerShape(5.dp)).border(1.dp, colors.border, RoundedCornerShape(5.dp)).padding(5.dp), verticalAlignment = Alignment.CenterVertically) {
                        Text(p.name, Modifier.weight(1f), color = colors.mutedInk)
                        TextButton(onClick = { onUnarchive(p.id) }, modifier = Modifier.heightIn(min = 48.dp)) { Text("Unarchive") }
                    }
                }
            }
            if (selectedProjectId != null) {
                item {
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        Text("Project notes", Modifier.weight(1f), color = colors.ink, fontWeight = FontWeight.Bold)
                        TextButton(onClick = onClearProject, modifier = Modifier.heightIn(min = 48.dp)) { Text("All projects") }
                    }
                }
                if (projectNotes.isEmpty()) item { Text("No notes in this project.", color = colors.mutedInk) }
                items(projectNotes, key = { "project-note-" + it.id }) { note ->
                    TextButton(onClick = { onOpen(note) }, modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)) {
                        Text(note.title.ifBlank { "Untitled" }, Modifier.fillMaxWidth(), color = colors.ink)
                    }
                }
            }
            item { Text("Recent Files", color = colors.ink, fontWeight = FontWeight.Bold) }
            if (recent.isEmpty()) item { Text("No recent notes.", color = colors.mutedInk) }
            items(recent, key = { "recent-" + it.id }) { note ->
                Row(Modifier.fillMaxWidth().background(if (colors.isAmoled) colors.surface else Color(0xFFEFECE4), RoundedCornerShape(8.dp))
                    .clickable { onOpen(note) }.padding(horizontal = 10.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Outlined.Description, contentDescription = "Note file", tint = colors.mutedInk, modifier = Modifier.size(18.dp))
                    Column(Modifier.weight(1f).padding(start = 9.dp)) {
                        Text(note.title.ifBlank { "Untitled" }, color = colors.ink, maxLines = 1)
                        Text(recentDateFormat.format(Date(note.updatedAt)), color = colors.mutedInk, style = MaterialTheme.typography.labelSmall)
                    }
                }
            }
            item {
                Row(Modifier.fillMaxWidth().height(48.dp).background(colors.vault, RoundedCornerShape(3.dp))
                    .then(if (colors.isAmoled) Modifier else Modifier.maskingTape(widthFraction = .13f, angleDegrees = -30f).maskingTape(widthFraction = .13f, angleDegrees = 30f))
                    .clickable(onClick = onOpenVault).padding(horizontal = 12.dp), verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Outlined.Lock, contentDescription = "Encrypted Vault", tint = Color(0xFFCFCFC8), modifier = Modifier.size(20.dp))
                    Text("Encrypted Vault", Modifier.weight(1f).padding(start = 8.dp), color = Color(0xFFF4F2EA), fontWeight = FontWeight.SemiBold)
                    Text("• Vault", color = Color(0xFFB7B7B0), style = MaterialTheme.typography.labelMedium)
                }
                Text("Vault content remains encrypted and authentication-gated.", color = colors.mutedInk, style = MaterialTheme.typography.bodySmall)
            }
        }
    }
    deleting?.let { p -> AlertDialog(onDismissRequest = { deleting = null }, title = { Text("Delete project?") }, text = { Text("Notes will be kept and detached from this project.") }, confirmButton = { TextButton(onClick = { deleting = null; onDelete(p.id) }) { Text("Delete") } }, dismissButton = { TextButton(onClick = { deleting = null }) { Text("Cancel") } }) }
}

@Composable
fun BatchBEditorContent(note: NoteEntity?, category: String, projects: List<ProjectEntity>, attachments: List<VoiceMemoEntity>, onSave: (NoteEntity) -> Unit, onAutosave: suspend (NoteEntity) -> Unit, onDelete: (NoteEntity) -> Unit, onDirty: (Boolean) -> Unit, onAttach: suspend (String, String) -> Unit, onDeleteAttachment: (String) -> Unit, onDiscard: () -> Unit) {
    val colors = LocalThoughtsDraftsColors.current
    val scope = rememberCoroutineScope()
    var title by rememberSaveable(note?.id) { mutableStateOf(note?.title.orEmpty()) }
    var tags by rememberSaveable(note?.id) { mutableStateOf(note?.tags.orEmpty()) }
    var bodyValue by remember(note?.id) { mutableStateOf(TextFieldValue(note?.body.orEmpty(), TextRange(note?.body.orEmpty().length))) }
    val body = bodyValue.text
    var draftId by rememberSaveable(note?.id) { mutableStateOf(note?.id ?: UUID.randomUUID().toString()) }
    var pinned by rememberSaveable(note?.id) { mutableStateOf(note?.pinned ?: false) }
    var archived by rememberSaveable(note?.id) { mutableStateOf(note?.archived ?: false) }
    var projectId by remember(note?.id) { mutableStateOf(note?.projectId) }
    var projectMenuExpanded by remember { mutableStateOf(false) }
    var savedLabel by rememberSaveable(note?.id) { mutableStateOf("Saved") }
    var confirmDelete by remember { mutableStateOf(false) }
    var confirmDiscard by remember { mutableStateOf(false) }
    var historyEntries by remember(note?.id) { mutableStateOf(listOf(body)) }
    var historyIndex by remember(note?.id) { mutableIntStateOf(0) }
    val history = EditorTextHistory(historyEntries, historyIndex)
    val dirty = title != note?.title.orEmpty() || tags != note?.tags.orEmpty() || body != note?.body.orEmpty() || pinned != (note?.pinned ?: false) || archived != (note?.archived ?: false) || projectId != note?.projectId
    fun updateBody(value: TextFieldValue) {
        bodyValue = value
        val next = history.push(value.text)
        historyEntries = next.entries
        historyIndex = next.index
    }
    fun format(mark: String) { updateBody(EditorFormatting.apply(bodyValue, mark)) }
    LaunchedEffect(dirty) { onDirty(dirty) }
    BackHandler(dirty) { confirmDiscard = true }
    LaunchedEffect(title, tags, body, pinned, archived, projectId, category, note?.id) {
        if (!dirty) return@LaunchedEffect
        if (title.isBlank() && body.isBlank()) { savedLabel = "Draft"; return@LaunchedEffect }
        savedLabel = "Saving…"
        delay(650)
        val now = System.currentTimeMillis()
        onAutosave(NoteEntity(note?.id ?: draftId, title.trim().ifBlank { "Untitled" }, body, category, projectId, pinned, archived, note?.createdAt ?: now, now, tags.trim()))
        savedLabel = "Saved ✓"
    }
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 8.dp).background(if (colors.isAmoled) colors.paper else PaperPalette.WarmIvory, RoundedCornerShape(3.dp)).then(if (colors.isAmoled) Modifier else Modifier.dotGridBackground(Color(0x40A9A497), 12.dp, .65.dp)).then(if (colors.isAmoled) Modifier else Modifier.maskingTape(widthFraction = .18f, angleDegrees = -28f).maskingTape(widthFraction = .23f, angleDegrees = -1f).maskingTape(widthFraction = .18f, angleDegrees = -26f)).softExtruded(cornerRadius = 3.dp).padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(category, color = colors.coral, fontWeight = FontWeight.Bold)
            Text(if (dirty) "Unsaved" else savedLabel.removeSuffix(" ✓"), color = if (dirty) colors.coral else colors.mutedInk)
        }
        if (note != null) Row(verticalAlignment = Alignment.CenterVertically) {
            Text("Pinned", Modifier.weight(1f), color = colors.ink); PaperPillToggle(pinned) { pinned = it }
            Text("Archived", Modifier.weight(1f), color = colors.ink); PaperPillToggle(archived) { archived = it }
        }
        PaperInput(title, { title = it }, Modifier.fillMaxWidth(), "Title", 22.sp)
        PaperInput(tags, { tags = it }, Modifier.fillMaxWidth(), "#tags")
        Box {
            OutlinedButton(onClick = { projectMenuExpanded = true }, modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)) {
                Text(projects.firstOrNull { it.id == projectId }?.name ?: "No project")
            }
            DropdownMenu(expanded = projectMenuExpanded, onDismissRequest = { projectMenuExpanded = false }) {
                DropdownMenuItem(text = { Text("No project") }, onClick = { projectId = null; projectMenuExpanded = false })
                projects.filterNot { it.archived }.forEach { project ->
                    DropdownMenuItem(text = { Text(project.name) }, onClick = { projectId = project.id; projectMenuExpanded = false })
                }
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
            TextButton(enabled = history.canUndo, onClick = { val previous = history.undo(); historyEntries = previous.entries; historyIndex = previous.index; bodyValue = TextFieldValue(previous.current, TextRange(previous.current.length)) }) { Text("Undo") }
            TextButton(enabled = history.canRedo, onClick = { val next = history.redo(); historyEntries = next.entries; historyIndex = next.index; bodyValue = TextFieldValue(next.current, TextRange(next.current.length)) }) { Text("Redo") }
            TextButton(onClick = { format("**") }) { Text("Bold") }
            TextButton(onClick = { format("_") }) { Text("Italic") }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
            TextButton(onClick = { format("### ") }) { Text("Heading") }
            TextButton(onClick = { format("- ") }) { Text("Bullet") }
            TextButton(onClick = { format("- [ ] ") }) { Text("Checklist") }
            TextButton(onClick = { format("CODE") }) { Text("Code") }
        }
        BasicTextField(value = bodyValue, onValueChange = ::updateBody, modifier = Modifier.fillMaxWidth().heightIn(min = 180.dp).padding(vertical = 8.dp), textStyle = MaterialTheme.typography.bodyLarge.copy(color = colors.ink), decorationBox = { inner -> Column { if (bodyValue.text.isEmpty()) Text("Write your thought...", color = colors.mutedInk); inner() } })
        VoiceMemoPanel(onSaved = { path ->
            scope.launch {
                val ownerId = note?.id ?: draftId
                if (note == null && title.isBlank() && body.isBlank()) {
                    java.io.File(path).delete()
                    return@launch
                }
                if (note == null) {
                    val now = System.currentTimeMillis()
                    onAutosave(NoteEntity(ownerId, title.trim().ifBlank { "Untitled" }, body, category, projectId, pinned, archived, now, now, tags.trim()))
                }
                onAttach(ownerId, path)
            }
        })
        if (attachments.isNotEmpty()) {
            Text("Attached voice memos", color = colors.ink, fontWeight = FontWeight.Bold)
            attachments.forEach { a -> Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Text(a.filePath.substringAfterLast('/'), Modifier.weight(1f), color = colors.ink)
                VoiceMemoPlaybackRow(a.filePath)
                TextButton(onClick = { onDeleteAttachment(a.id) }) { Text("Remove") }
            } }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Button(onClick = {
                val now = System.currentTimeMillis()
                onSave(NoteEntity(note?.id ?: draftId, title.trim().ifBlank { "Untitled" }, body, category, projectId, pinned, archived, note?.createdAt ?: now, now, tags.trim()))
            }, modifier = Modifier.weight(1f), enabled = title.isNotBlank() || body.isNotBlank()) { Text("Save note") }
            if (note != null) TextButton(onClick = { confirmDelete = true }) { Text("Delete") }
        }
    }
    if (confirmDelete && note != null) AlertDialog(onDismissRequest = { confirmDelete = false }, title = { Text("Delete note?") }, text = { Text("This note will be permanently deleted.") }, confirmButton = { TextButton(onClick = { confirmDelete = false; onDelete(note) }) { Text("Delete") } }, dismissButton = { TextButton(onClick = { confirmDelete = false }) { Text("Cancel") } })
    if (confirmDiscard) AlertDialog(onDismissRequest = { confirmDiscard = false }, title = { Text("Discard changes?") }, text = { Text("Unsaved editor changes will be discarded.") }, confirmButton = { TextButton(onClick = { confirmDiscard = false; onDiscard() }) { Text("Discard") } }, dismissButton = { TextButton(onClick = { confirmDiscard = false }) { Text("Keep editing") } })
}


@Composable
private fun VoiceMemoPlaybackRow(path: String) {
    val playback = remember(path) { AndroidVoicePlayback() }
    var playing by remember(path) { mutableStateOf(false) }
    DisposableEffect(playback) { onDispose { playback.stop() } }
    TextButton(
        onClick = {
            if (playing) {
                playback.stop()
                playing = false
            } else {
                val file = java.io.File(path)
                if (file.isFile && file.length() > 0L) {
                    playback.play(file) { playing = false }
                    playing = true
                }
            }
        },
        modifier = Modifier.heightIn(min = 48.dp)
    ) { Text(if (playing) "Stop" else "Play") }
}
