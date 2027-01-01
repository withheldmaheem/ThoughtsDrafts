package com.marufallammahim.thoughtsdrafts.ui

import com.marufallammahim.thoughtsdrafts.diagnostics.AppDiagnostics

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.Crossfade
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.core.snap
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.Canvas
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import com.marufallammahim.thoughtsdrafts.ui.components.FolderTabShape
import com.marufallammahim.thoughtsdrafts.ui.components.MotionSpecs
import com.marufallammahim.thoughtsdrafts.ui.components.SkeletonRows
import com.marufallammahim.thoughtsdrafts.ui.components.maskingTape
import com.marufallammahim.thoughtsdrafts.ui.components.TapeAnchor
import com.marufallammahim.thoughtsdrafts.ui.components.PaperPillToggle
import com.marufallammahim.thoughtsdrafts.ui.components.tornPaperHeader
import com.marufallammahim.thoughtsdrafts.ui.components.softExtruded
import com.marufallammahim.thoughtsdrafts.ui.components.dotGridBackground
import com.marufallammahim.thoughtsdrafts.ui.components.paperPress
import com.marufallammahim.thoughtsdrafts.ui.theme.PaperPalette

import androidx.compose.foundation.border
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.automirrored.rounded.FormatListBulleted
import androidx.compose.material.icons.automirrored.rounded.Redo
import androidx.compose.material.icons.automirrored.rounded.Undo
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material3.IconButton
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.MoreVert
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.rounded.LockOpen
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.marufallammahim.thoughtsdrafts.data.NoteEntity
import com.marufallammahim.thoughtsdrafts.data.ProjectEntity
import com.marufallammahim.thoughtsdrafts.data.TaskEntity
import com.marufallammahim.thoughtsdrafts.data.VoiceMemoEntity
import com.marufallammahim.thoughtsdrafts.media.AndroidVoicePlayback
import com.marufallammahim.thoughtsdrafts.media.VoiceMemoPanel
import com.marufallammahim.thoughtsdrafts.ui.theme.LocalThoughtsDraftsColors
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.text.DateFormat
import java.util.Date
import java.util.Calendar
import java.util.UUID
import java.util.Locale
import java.text.SimpleDateFormat

@Composable
fun BatchBStatus(status: ContentStatus) {
    val colors = LocalThoughtsDraftsColors.current
    if (status.loading) SkeletonRows(count = 2, modifier = Modifier.fillMaxWidth().background(colors.surface).padding(8.dp))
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
    var menuTaskId by remember { mutableStateOf<String?>(null) }
    var dateDialog by remember { mutableStateOf(false) }
    val todayStartMillis = remember { todayStart() }
    val dateFormatter = remember { DateFormat.getDateInstance() }
    // Persist immediately; the visual transition follows Room state and cannot be
    // stranded by a tab switch cancelling a composable-scoped delay.
    fun toggleTask(task: TaskEntity, checked: Boolean) {
        AppDiagnostics.recordTap("Todos", "toggle_checklist")
        onToggle(task, checked)
    }
    val dueDateFormat = remember { java.text.SimpleDateFormat("MMM d", Locale.getDefault()) }
    Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(7.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            PaperInput(title, { title = it }, Modifier.weight(1f), "Task title")
            Button(elevation = ButtonDefaults.buttonElevation(0.dp, 0.dp, 0.dp, 0.dp, 0.dp), enabled = title.isNotBlank(), onClick = {
                val old = editing
                onSave(TaskEntity(old?.id ?: UUID.randomUUID().toString(), title.trim(), old?.completed ?: false, priority, dueAt, category))
                title = ""; category = "Personal"; priority = 1; dueAt = null; editing = null
            }) { Text(if (editing == null) "Add" else "Save") }
        }
        Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(5.dp), verticalAlignment = Alignment.CenterVertically) {
            (0..3).forEach { p -> PaperChoiceChip("P$p", priority == p) { priority = p } }
            OutlinedButton(onClick = { dateDialog = true }) { Text(dueAt?.let { dateFormatter.format(Date(it)) } ?: "Due date") }
            if (dueAt != null) TextButton(onClick = { dueAt = null }) { Text("Clear") }
        }
        Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            listOf("Personal", "Work", "Study", "Health", "Other").forEach { c -> PaperChoiceChip(c, category == c) { category = c } }
        }
        BatchBStatus(status)
        if (tasks.isEmpty() && !status.loading && status.error == null) Text("No tasks yet. Add one above.", color = colors.mutedInk)
        LazyColumn(Modifier.weight(1f), contentPadding = PaddingValues(bottom = 90.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            items(tasks, key = { it.id }, contentType = { "task" }) { task ->
                val displayChecked = task.completed
                val strikeProgress by animateFloatAsState(if (displayChecked) 1f else 0f, tween(MotionSpecs.CheckboxMillis), label = "todo-strike")
                val textAlpha by animateFloatAsState(if (displayChecked) .5f else 1f, tween(MotionSpecs.CheckboxMillis), label = "todo-text-alpha")
                val overdue = !task.completed && task.dueAt?.let { it < todayStartMillis } == true
                Row(Modifier.animateItem().fillMaxWidth().heightIn(min = 52.dp)
                    .softExtruded(cornerRadius = 2.dp)
                    .background(when { task.completed -> colors.teal; task.priority <= 0 || overdue -> colors.coral; task.priority == 1 -> colors.mustard; else -> colors.paper }, RoundedCornerShape(2.dp))
                    .then(if (!colors.isAmoled) Modifier.maskingTape(widthFraction = .16f, angleDegrees = if (task.id.hashCode() % 2 == 0) -12f else 12f) else Modifier)
                    .paperPress(onClick = { toggleTask(task, !displayChecked) }).padding(horizontal = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    PaperCheckbox(displayChecked, { toggleTask(task, it) }, Modifier.semantics { contentDescription = if (task.completed) "Mark ${task.title} incomplete" else "Mark ${task.title} complete" })
                    Text(task.title, Modifier.weight(1f).drawWithContent {
                        drawContent()
                        if (strikeProgress > 0f) drawLine(
                            color = colors.ink.copy(alpha = .65f),
                            start = androidx.compose.ui.geometry.Offset(0f, size.height / 2f),
                            end = androidx.compose.ui.geometry.Offset(size.width * strikeProgress, size.height / 2f),
                            strokeWidth = 1.5.dp.toPx()
                        )
                    }.graphicsLayer { alpha = textAlpha }, color = colors.ink, maxLines = 1, overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
                        textDecoration = TextDecoration.None)
                    val badge = if (task.completed) "Done" else if (overdue) "Overdue" else task.dueAt?.let { dueDateFormat.format(Date(it)) } ?: "P${task.priority}"
                    Box(Modifier.background(if (colors.isAmoled) colors.surface.copy(alpha = .75f) else Color.White.copy(alpha = .32f), RoundedCornerShape(6.dp)).padding(horizontal = 8.dp, vertical = 4.dp)) {
                        Text(badge, color = colors.ink, style = MaterialTheme.typography.labelSmall, maxLines = 1, overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis)
                    }
                    Box {
                        IconButton(onClick = { menuTaskId = task.id }, modifier = Modifier.size(48.dp)) {
                            Icon(Icons.Outlined.MoreVert, contentDescription = "Task actions", tint = colors.ink, modifier = Modifier.size(20.dp))
                        }
                        DropdownMenu(expanded = menuTaskId == task.id, onDismissRequest = { menuTaskId = null }) {
                            DropdownMenuItem(text = { Text("Edit") }, onClick = {
                                menuTaskId = null; editing = task; title = task.title; category = task.category; priority = task.priority; dueAt = task.dueAt
                            })
                            DropdownMenuItem(text = { Text("Delete") }, onClick = { menuTaskId = null; deleting = task })
                        }
                    }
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
    Box(Modifier.height(36.dp)
        .background(if (colors.isAmoled) (if (selected) colors.surface else colors.canvas) else if (selected) Color(0xFFEFE6D4) else Color(0xFFF3F2ED), RoundedCornerShape(50))
        .border(1.dp, if (colors.isAmoled) (if (selected) colors.ink else colors.border) else if (selected) Color(0xFFCFC5B2) else colors.border, RoundedCornerShape(50))
        .paperPress(onClick = onClick).padding(horizontal = 12.dp), contentAlignment = Alignment.Center) {
        Text(label, color = if (colors.isAmoled && !selected) colors.mutedInk else colors.ink, style = MaterialTheme.typography.labelMedium)
    }
}
@Composable
fun PaperCheckbox(checked: Boolean, onChecked: (Boolean) -> Unit, modifier: Modifier = Modifier) {
    val colors = LocalThoughtsDraftsColors.current
    val progress by androidx.compose.animation.core.animateFloatAsState(if (checked) 1f else 0f, animationSpec = androidx.compose.animation.core.tween(MotionSpecs.CheckboxMillis), label = "paper-checkbox")
    val touchModifier = modifier.size(48.dp).paperPress(onClick = { onChecked(!checked) })
        .drawWithCache {
            val boxSize = 20.dp.toPx()
            val left = (size.width - boxSize) / 2f
            val top = (size.height - boxSize) / 2f
            val fullPath = androidx.compose.ui.graphics.Path().apply {
                moveTo(left + boxSize * .22f, top + boxSize * .52f)
                lineTo(left + boxSize * .43f, top + boxSize * .72f)
                lineTo(left + boxSize * .82f, top + boxSize * .27f)
            }
            val measure = androidx.compose.ui.graphics.PathMeasure().apply { setPath(fullPath, false) }
            val animatedPath = androidx.compose.ui.graphics.Path()
            onDrawWithContent {
                drawContent()
                drawRoundRect(colors.ink.copy(alpha = .72f), topLeft = androidx.compose.ui.geometry.Offset(left, top),
                    size = androidx.compose.ui.geometry.Size(boxSize, boxSize), cornerRadius = androidx.compose.ui.geometry.CornerRadius(3.dp.toPx()),
                    style = Stroke(width = 1.6.dp.toPx()))
                if (progress > 0f) {
                    animatedPath.reset()
                    measure.getSegment(0f, measure.length * progress, animatedPath, true)
                    drawPath(animatedPath, colors.ink, style = Stroke(width = 1.8.dp.toPx(), cap = StrokeCap.Round))
                }
            }
        }
    Canvas(touchModifier) { }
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
    onSelectProject: (String) -> Unit, onClearProject: () -> Unit, onOpen: (NoteEntity) -> Unit, onOpenVault: () -> Unit,
    vaultNoteCount: Int, vaultUnlocked: Boolean, hidePreviews: Boolean = false, onCreateNote: () -> Unit = {}
) {
    val colors = LocalThoughtsDraftsColors.current
    var name by rememberSaveable { mutableStateOf("") }
    var editing by remember { mutableStateOf<ProjectEntity?>(null) }
    var deleting by remember { mutableStateOf<ProjectEntity?>(null) }
    var menuProjectId by remember { mutableStateOf<String?>(null) }
    Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(7.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            PaperInput(name, { name = it }, Modifier.weight(1f), "Project name")
            Button(elevation = ButtonDefaults.buttonElevation(0.dp, 0.dp, 0.dp, 0.dp, 0.dp), enabled = name.isNotBlank(), onClick = { val old = editing; if (old == null) onCreate(name) else onRename(old.id, name); name = ""; editing = null }) { Text(if (editing == null) "Create" else "Rename") }
        }
        BatchBStatus(status)
        if (projects.isEmpty() && !status.loading && status.error == null) Text("No projects yet.", color = colors.mutedInk)
        val recentDateFormat = remember { DateFormat.getDateTimeInstance() }
        LazyColumn(Modifier.weight(1f), contentPadding = PaddingValues(bottom = 90.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
            item(key = "project-grid") {
                AnimatedVisibility(visible = selectedProjectId == null, enter = slideInHorizontally(tween(180)) { -it / 5 } + fadeIn(tween(180)), exit = slideOutHorizontally(tween(160)) { -it } + fadeOut(tween(140))) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                projects.chunked(3).forEach { rowProjects ->
                Row(Modifier.animateItem().fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    rowProjects.forEach { p ->
                        val countFlow = remember(p.id) { observeActiveNoteCount(p.id) }
                        val activeCount by countFlow.collectAsState(initial = 0)
                        var progressStarted by remember(p.id) { mutableStateOf(false) }
                        LaunchedEffect(Unit) { progressStarted = true }
                        val animatedProgress by animateFloatAsState(if (progressStarted) (activeCount / 20f).coerceIn(.04f, 1f) else 0f, animationSpec = tween(240), label = "project-note-progress")
                        val folderColor = if (colors.isAmoled) colors.paper else when (Math.floorMod(p.id.hashCode(), 5)) {
                            0 -> colors.mustard
                            1 -> colors.coral
                            2 -> colors.teal
                            3 -> PaperPalette.WarmIvory
                            else -> PaperPalette.OliveMustard
                        }
                        var folderPressed by remember(p.id) { mutableStateOf(false) }
                        val folderBorder by animateColorAsState(if (folderPressed) colors.ink else colors.border, tween(120), label = "project-folder-border")
                        Box(Modifier.weight(1f).heightIn(min = 112.dp).clip(FolderTabShape).softExtruded(cornerRadius = 16.dp)
                            .background(folderColor, FolderTabShape)
                            .border(1.dp, folderBorder, FolderTabShape)
                            .then(if (colors.isAmoled) Modifier else Modifier.maskingTape(widthFraction = .22f, angleDegrees = 12f))
                            .clipToBounds()
                            .paperPress(onPressState = { folderPressed = it }, onClick = { onSelectProject(p.id) }).padding(start = 9.dp, top = 19.dp, end = 7.dp, bottom = 7.dp)) {
                            Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.SpaceBetween) {
                                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                                    Text(p.name, Modifier.weight(1f), color = colors.ink, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    Box {
                                        IconButton(onClick = { menuProjectId = p.id }, modifier = Modifier.size(48.dp)) {
                                            Icon(Icons.Outlined.MoreVert, contentDescription = "Project actions", tint = colors.ink, modifier = Modifier.size(17.dp))
                                        }
                                        DropdownMenu(expanded = menuProjectId == p.id, onDismissRequest = { menuProjectId = null }) {
                                            DropdownMenuItem(text = { Text("Rename") }, onClick = { menuProjectId = null; editing = p; name = p.name })
                                            DropdownMenuItem(text = { Text("Archive") }, onClick = { menuProjectId = null; onArchive(p.id) })
                                            DropdownMenuItem(text = { Text("Delete") }, onClick = { menuProjectId = null; deleting = p })
                                        }
                                    }
                                }
                                Text("• $activeCount notes", color = colors.ink, style = MaterialTheme.typography.labelSmall)
                                Box(Modifier.fillMaxWidth().height(5.dp).background(Color.Black.copy(alpha = .12f), RoundedCornerShape(50))) {
                                    Box(Modifier.fillMaxWidth(animatedProgress).height(5.dp).background(colors.ink.copy(alpha = .55f), RoundedCornerShape(50)))
                                }
                            }
                        }
                    }
                    repeat(3 - rowProjects.size) { Spacer(Modifier.weight(1f)) }
                }
                }
                }
                }
            }
            if (archivedProjects.isNotEmpty()) {
                item { Text("Archived projects", color = colors.ink, fontWeight = FontWeight.Bold) }
                items(archivedProjects, key = { "archived-" + it.id }, contentType = { "archived-project" }) { p ->
                    var unarchiving by remember(p.id) { mutableStateOf(false) }
                    val slideX = remember(p.id) { Animatable(0f) }
                    val rowAlpha = remember(p.id) { Animatable(1f) }
                    LaunchedEffect(unarchiving) {
                        if (unarchiving) {
                            coroutineScope {
                                launch { slideX.animateTo(60f, tween(160)) }
                                launch { rowAlpha.animateTo(0f, tween(160)) }
                            }
                            onUnarchive(p.id)
                        }
                    }
                    Row(Modifier.animateItem().graphicsLayer { translationX = slideX.value.dp.toPx(); alpha = rowAlpha.value }.fillMaxWidth().background(colors.paper, RoundedCornerShape(5.dp)).border(1.dp, colors.border, RoundedCornerShape(5.dp)).padding(5.dp), verticalAlignment = Alignment.CenterVertically) {
                        Text(p.name, Modifier.weight(1f), color = colors.mutedInk)
                        TextButton(onClick = { unarchiving = true }, enabled = !unarchiving, modifier = Modifier.heightIn(min = 48.dp)) { Text("Unarchive") }
                    }
                }
            }
            item {
                AnimatedContent(
                    targetState = selectedProjectId != null,
                    transitionSpec = {
                        (slideInHorizontally(tween(180)) { if (targetState) it else -it / 3 } + fadeIn(tween(180))) togetherWith
                            (slideOutHorizontally(tween(180)) { if (targetState) -it / 3 else it } + fadeOut(tween(140)))
                    },
                    label = "project-grid-to-notes"
                ) { showingNotes ->
                    if (showingNotes) {
                        Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            val selectedProject = projects.firstOrNull { it.id == selectedProjectId }
                            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                                Text(selectedProject?.name ?: "Project", Modifier.weight(1f), color = colors.ink, fontWeight = FontWeight.Bold)
                                TextButton(onClick = onClearProject, modifier = Modifier.heightIn(min = 48.dp)) { Text("← Back") }
                            }
                            AnimatedVisibility(
                                visible = projectNotes.isEmpty(),
                                enter = expandVertically(tween(180)) + fadeIn(tween(160)),
                                exit = shrinkVertically(tween(140)) + fadeOut(tween(120))
                            ) {
                                Box(Modifier.fillMaxWidth().padding(vertical = 24.dp), contentAlignment = Alignment.Center) {
                                    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                        Text("No notes in this project", color = colors.mutedInk)
                                        Button(elevation = ButtonDefaults.buttonElevation(0.dp, 0.dp, 0.dp, 0.dp, 0.dp), onClick = onCreateNote, modifier = Modifier.heightIn(min = 48.dp)) { Text("Add note") }
                                    }
                                }
                            }
                            projectNotes.forEach { note ->
                                TextButton(onClick = { onOpen(note) }, modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)) {
                                    Text(if (hidePreviews) "Private note" else note.title.ifBlank { "Untitled" }, Modifier.fillMaxWidth(), color = colors.ink, maxLines = 1, overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis)
                                }
                            }
                        }
                    } else {
                        Spacer(Modifier.height(1.dp))
                    }
                }
            }
            if (selectedProjectId == null) item { Text("Recent Files", color = colors.ink, fontWeight = FontWeight.Bold) }
            if (selectedProjectId == null && recent.isEmpty()) item { Text("No recent notes.", color = colors.mutedInk) }
            if (selectedProjectId == null) items(recent, key = { "recent-" + it.id }, contentType = { "recent-note" }) { note ->
                Row(Modifier.fillMaxWidth().paperPress(onClick = { onOpen(note) })
                    .background(if (colors.isAmoled) colors.surface else Color(0xFFEFECE4), RoundedCornerShape(8.dp))
                    .padding(horizontal = 10.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Outlined.Description, contentDescription = "Note file", tint = colors.mutedInk, modifier = Modifier.size(18.dp))
                    Column(Modifier.weight(1f).padding(start = 9.dp)) {
                        Text(if (hidePreviews) "Private note" else note.title.ifBlank { "Untitled" }, color = colors.ink, maxLines = 1, overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis)
                        Text(recentDateFormat.format(Date(note.updatedAt)), color = colors.mutedInk, style = MaterialTheme.typography.labelSmall)
                    }
                }
            }
            if (selectedProjectId == null) item {
                Row(Modifier.fillMaxWidth().height(48.dp).tornPaperHeader(paper = colors.vault, ink = colors.ink)
                    .then(if (colors.isAmoled) Modifier else Modifier.maskingTape(widthFraction = .13f, angleDegrees = -30f, anchor = TapeAnchor.TopStart).maskingTape(widthFraction = .13f, angleDegrees = 30f, anchor = TapeAnchor.TopEnd))
                    .paperPress(onClick = onOpenVault).padding(horizontal = 12.dp), verticalAlignment = Alignment.CenterVertically) {
                    val unlockScale by animateFloatAsState(if (vaultUnlocked) 1.12f else 1f, MotionSpecs.TactileSpring, label = "vault-unlock-pop")
                    Crossfade(targetState = vaultUnlocked, animationSpec = if (vaultUnlocked) tween(120) else snap(), label = "vault-lock-icon") { unlocked ->
                        Icon(if (unlocked) Icons.Rounded.LockOpen else Icons.Outlined.Lock, contentDescription = if (unlocked) "Vault unlocked" else "Encrypted Vault", tint = Color(0xFFCFCFC8), modifier = Modifier.size(20.dp).graphicsLayer { scaleX = if (unlocked) unlockScale else 1f; scaleY = if (unlocked) unlockScale else 1f })
                    }
                    Text("Encrypted Vault", Modifier.weight(1f).padding(start = 8.dp), color = Color(0xFFF4F2EA), fontWeight = FontWeight.SemiBold)
                    Text(if (vaultUnlocked) "• $vaultNoteCount" else "Locked", color = Color(0xFFB7B7B0), style = MaterialTheme.typography.labelMedium)
                }
                Text("Vault content remains encrypted and authentication-gated.", color = colors.mutedInk, style = MaterialTheme.typography.bodySmall)
            }
        }
    }
    deleting?.let { p -> AlertDialog(onDismissRequest = { deleting = null }, title = { Text("Delete project?") }, text = { Text("Notes will be kept and detached from this project.") }, confirmButton = { TextButton(onClick = { deleting = null; onDelete(p.id) }) { Text("Delete") } }, dismissButton = { TextButton(onClick = { deleting = null }) { Text("Cancel") } }) }
}

@Composable
fun BatchBEditorContent(note: NoteEntity?, category: String, sessionKey: String, projects: List<ProjectEntity>, attachments: List<VoiceMemoEntity>, onSave: (NoteEntity) -> Unit, onAutosave: suspend (NoteEntity) -> Unit, onDelete: (NoteEntity) -> Unit, onDirty: (Boolean) -> Unit, onAttach: suspend (String, String) -> Unit, onDeleteAttachment: (String) -> Unit, onDiscard: () -> Unit) {
    val colors = LocalThoughtsDraftsColors.current
    val scope = rememberCoroutineScope()
    var title by rememberSaveable(sessionKey) { mutableStateOf(note?.title.orEmpty()) }
    var tags by rememberSaveable(sessionKey) { mutableStateOf(note?.tags.orEmpty()) }
    var bodyValue by rememberSaveable(sessionKey, stateSaver = TextFieldValue.Saver) { mutableStateOf(TextFieldValue(note?.body.orEmpty(), TextRange(note?.body.orEmpty().length))) }
    val body = bodyValue.text
    var draftId by rememberSaveable(sessionKey) { mutableStateOf(note?.id ?: sessionKey) }
    var pinned by rememberSaveable(sessionKey) { mutableStateOf(note?.pinned ?: false) }
    var archived by rememberSaveable(sessionKey) { mutableStateOf(note?.archived ?: false) }
    var projectId by rememberSaveable(sessionKey) { mutableStateOf(note?.projectId) }
    var projectMenuExpanded by remember { mutableStateOf(false) }
    var savedLabel by rememberSaveable(sessionKey) { mutableStateOf("Saved") }
    var confirmDelete by remember { mutableStateOf(false) }
    var confirmDiscard by remember { mutableStateOf(false) }
    var historyEntries by rememberSaveable(sessionKey) { mutableStateOf(listOf(body)) }
    var historyIndex by rememberSaveable(sessionKey) { mutableIntStateOf(0) }
    val history = EditorTextHistory(historyEntries, historyIndex)
    LaunchedEffect(note?.id) {
        if (note != null && draftId == sessionKey && title.isEmpty() && tags.isEmpty() &&
            body.isEmpty() && historyEntries == listOf("")) {
            draftId = note.id
            title = note.title
            tags = note.tags
            bodyValue = TextFieldValue(note.body, TextRange(note.body.length))
            pinned = note.pinned
            archived = note.archived
            projectId = note.projectId
            historyEntries = listOf(note.body)
            historyIndex = 0
        }
    }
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
    Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Column(Modifier.weight(1f).fillMaxWidth().padding(horizontal = 8.dp)
            .softExtruded(cornerRadius = 3.dp)
            .background(if (colors.isAmoled) colors.paper else PaperPalette.WarmIvory, RoundedCornerShape(3.dp))
            .then(if (colors.isAmoled) Modifier else Modifier.dotGridBackground(Color(0x40A9A497), 12.dp, .65.dp))
            .then(if (colors.isAmoled) Modifier else Modifier
                .maskingTape(widthFraction = .18f, angleDegrees = -28f, anchor = TapeAnchor.TopStart)
                .maskingTape(widthFraction = .23f, angleDegrees = -1f, anchor = TapeAnchor.TopCenter)
                .maskingTape(widthFraction = .18f, angleDegrees = -26f, anchor = TapeAnchor.BottomEnd))) {
            Column(Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text(category, color = colors.coral, fontWeight = FontWeight.Bold)
                Text(if (dirty) "Unsaved" else savedLabel.removeSuffix(" ✓"), color = if (dirty) colors.coral else colors.mutedInk)
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("Pinned", Modifier.weight(1f), color = colors.ink); PaperPillToggle(pinned) { pinned = it }
                Text("Archived", Modifier.weight(1f), color = colors.ink); PaperPillToggle(archived) { archived = it }
            }
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                PaperInput(title, { title = it }, Modifier.weight(1f), "Title", 22.sp)
                tags.split(',').map { it.trim() }.filter { it.isNotEmpty() }.take(3).forEachIndexed { index, tag ->
                    Box(Modifier.background(if (colors.isAmoled) colors.surface else listOf(colors.mustard, colors.coral, colors.teal)[index % 3], RoundedCornerShape(50))
                        .border(1.dp, if (colors.isAmoled) colors.border else Color.Transparent, RoundedCornerShape(50))
                        .padding(horizontal = 7.dp, vertical = 4.dp)) {
                        Text("#$tag", color = colors.ink, style = MaterialTheme.typography.labelSmall, maxLines = 1, overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis)
                    }
                }
            }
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
            BasicTextField(value = bodyValue, onValueChange = ::updateBody, modifier = Modifier.fillMaxWidth().heightIn(min = 180.dp).padding(vertical = 8.dp), textStyle = MaterialTheme.typography.bodyLarge.copy(color = colors.ink), decorationBox = { inner -> Column { if (bodyValue.text.isEmpty()) Text("Write your thought...", color = colors.mutedInk); inner() } })
            VoiceMemoPanel(onSaved = { path ->
                scope.launch {
                    val ownerId = note?.id ?: draftId
                    if (note == null) {
                        val now = System.currentTimeMillis()
                        onAutosave(NoteEntity(ownerId, title.trim().ifBlank { "Untitled" }, body, category, projectId, pinned, archived, now, now, tags.trim()))
                    }
                    onAttach(ownerId, path)
                }
            })
            if (attachments.isNotEmpty()) {
                attachments.forEach { attachment -> Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    VoiceMemoPlaybackRow(attachment.filePath)
                    IconButton(onClick = { onDeleteAttachment(attachment.id) }, modifier = Modifier.size(48.dp)) {
                        Icon(Icons.Outlined.Delete, contentDescription = "Delete voice memo", tint = PaperPalette.Ink, modifier = Modifier.size(20.dp))
                    }
                } }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(elevation = ButtonDefaults.buttonElevation(0.dp, 0.dp, 0.dp, 0.dp, 0.dp), onClick = {
                    val now = System.currentTimeMillis()
                    onSave(NoteEntity(note?.id ?: draftId, title.trim().ifBlank { "Untitled" }, body, category, projectId, pinned, archived, note?.createdAt ?: now, now, tags.trim()))
                }, modifier = Modifier.weight(1f), enabled = title.isNotBlank() || body.isNotBlank()) { Text("Save note") }
                if (note != null) TextButton(onClick = { confirmDelete = true }) { Text("Delete") }
            }
        }
        }
        Row(Modifier.fillMaxWidth().heightIn(min = 52.dp).softExtruded(cornerRadius = 12.dp)
            .background(if (colors.isAmoled) colors.surface else Color(0xFFF2F1EC), RoundedCornerShape(12.dp))
            .border(1.dp, colors.border, RoundedCornerShape(12.dp))
            .horizontalScroll(rememberScrollState()).padding(horizontal = 3.dp),
            verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.Start) {
            PaperDockButton("Bold", onClick = { format("**") }) { Text("B", color = colors.ink, fontWeight = FontWeight.Bold) }
            PaperDockButton("Italic", onClick = { format("_") }) { Text("I", color = colors.ink, fontStyle = androidx.compose.ui.text.font.FontStyle.Italic) }
            PaperDockButton("Heading", onClick = { format("### ") }) { Text("H", color = colors.ink, fontWeight = FontWeight.Bold) }
            PaperDockButton("Bulleted list", onClick = { format("- ") }) { Icon(Icons.AutoMirrored.Rounded.FormatListBulleted, contentDescription = null, tint = colors.ink, modifier = Modifier.size(19.dp)) }
            PaperDockButton("Code block", onClick = { format("CODE") }) { Icon(Icons.Rounded.Code, contentDescription = null, tint = colors.ink, modifier = Modifier.size(19.dp)) }
            PaperDockButton("Vault privacy is managed separately", enabled = false, onClick = {}) { Icon(Icons.Outlined.Lock, contentDescription = null, tint = colors.mutedInk, modifier = Modifier.size(18.dp)) }
            Box(Modifier.width(1.dp).height(20.dp).background(colors.border))
            PaperDockButton("Undo", enabled = history.canUndo, onClick = { val previous = history.undo(); historyEntries = previous.entries; historyIndex = previous.index; bodyValue = TextFieldValue(previous.current, TextRange(previous.current.length)) }) { Icon(Icons.AutoMirrored.Rounded.Undo, contentDescription = null, tint = colors.ink, modifier = Modifier.size(19.dp)) }
            PaperDockButton("Redo", enabled = history.canRedo, onClick = { val next = history.redo(); historyEntries = next.entries; historyIndex = next.index; bodyValue = TextFieldValue(next.current, TextRange(next.current.length)) }) { Icon(Icons.AutoMirrored.Rounded.Redo, contentDescription = null, tint = colors.ink, modifier = Modifier.size(19.dp)) }
        }
    }
    if (confirmDelete && note != null) AlertDialog(onDismissRequest = { confirmDelete = false }, title = { Text("Delete note?") }, text = { Text("This note will be permanently deleted.") }, confirmButton = { TextButton(onClick = { confirmDelete = false; onDelete(note) }) { Text("Delete") } }, dismissButton = { TextButton(onClick = { confirmDelete = false }) { Text("Cancel") } })
    if (confirmDiscard) AlertDialog(onDismissRequest = { confirmDiscard = false }, title = { Text("Discard changes?") }, text = { Text("Unsaved editor changes will be discarded.") }, confirmButton = { TextButton(onClick = { confirmDiscard = false; onDiscard() }) { Text("Discard") } }, dismissButton = { TextButton(onClick = { confirmDiscard = false }) { Text("Keep editing") } })
}


@Composable
private fun PaperDockButton(description: String, enabled: Boolean = true, onClick: () -> Unit, content: @Composable () -> Unit) {
    Box(Modifier.size(48.dp).then(if (enabled) Modifier.paperPress(onClick = onClick) else Modifier)
        .semantics { contentDescription = description }, contentAlignment = Alignment.Center) { content() }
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
