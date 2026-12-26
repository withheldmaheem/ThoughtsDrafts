package com.marufallammahim.thoughtsdrafts.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Briefcase
import androidx.compose.material.icons.filled.CheckBox
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.NoteAdd
import androidx.compose.material.icons.filled.Settings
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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.marufallammahim.thoughtsdrafts.ui.theme.PaperPalette

private enum class Destination(val label: String) {
    HOME("Home"), TODO("To-Do"), CREATE("Create"), PROJECT("Project"), SETTINGS("Settings")
}

private data class SampleNote(val title: String, val preview: String, val tag: String, val color: Color)

private val sampleNotes = listOf(
    SampleNote("Midnight Ideas", "Zine covers\nPlaylists", "12/24", PaperPalette.Mustard),
    SampleNote("To-Do / Today", "☑ buy cardstock\n□ sketch", "Today", PaperPalette.Coral),
    SampleNote("Code Snippets", ".grid { display }\nflex layout", "12/26", PaperPalette.Teal),
    SampleNote("Story Snippets", "The city looked...\nNow morning", "Story", PaperPalette.Teal),
    SampleNote("Grocery List", "lemons, ink\n washi tape", "List", PaperPalette.Surface),
    SampleNote("Book List", "Zine history\nPaper craft", "Read", PaperPalette.Mustard),
    SampleNote("Pitch Draft", "Podcast ideas\nAudio brief", "Work", PaperPalette.Coral),
    SampleNote("Dev Notes", "API endpoints\nRefactor UI", "</>", PaperPalette.Surface),
    SampleNote("Meeting Notes", "2pm review\nDesign sync", "Today", PaperPalette.Teal)
)

@Composable
fun ThoughtsDraftsApp() {
    var destination by remember { mutableStateOf(Destination.HOME) }
    var query by remember { mutableStateOf("") }
    var filter by remember { mutableStateOf("All") }

    Surface(color = PaperPalette.Canvas, modifier = Modifier.fillMaxSize()) {
        Column(Modifier.fillMaxSize()) {
            Column(Modifier.weight(1f).padding(horizontal = 14.dp)) {
                BrandHeader(destination == Destination.CREATE)
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    modifier = Modifier.fillMaxWidth().height(54.dp),
                    singleLine = true,
                    placeholder = { Text("Search notes...", color = PaperPalette.MutedInk) },
                    shape = RoundedCornerShape(14.dp)
                )
                Spacer(Modifier.height(6.dp))
                FilterRow(destination, filter) { filter = it }
                Spacer(Modifier.height(8.dp))
                when (destination) {
                    Destination.HOME -> HomeContent(query)
                    Destination.TODO -> TodoContent(query)
                    Destination.CREATE -> EditorContent()
                    Destination.PROJECT -> ProjectContent(query)
                    Destination.SETTINGS -> SettingsContent(query)
                }
            }
            BottomNavigation(destination) { destination = it }
        }
    }
}

@Composable
private fun BrandHeader(saved: Boolean) {
    Column(
        Modifier.fillMaxWidth().padding(top = 28.dp, bottom = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(
            Modifier.background(PaperPalette.Surface, RoundedCornerShape(5.dp))
                .border(1.dp, Color.White.copy(alpha = .65f), RoundedCornerShape(5.dp))
                .padding(horizontal = 20.dp, vertical = 7.dp)
        ) {
            Text("Thoughts Drafts", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold, color = PaperPalette.Ink)
        }
        if (saved) Text("● Saved", style = MaterialTheme.typography.labelSmall, color = Color(0xFF469B67))
    }
}

@Composable
private fun FilterRow(destination: Destination, selected: String, onSelect: (String) -> Unit) {
    val filters = when (destination) {
        Destination.HOME -> listOf("All", "Ideas", "Work", "Code", "Personal", "Pinned")
        Destination.TODO -> listOf("All", "Today", "Urgent", "Work", "Done")
        Destination.CREATE -> listOf("Note", "To-Do", "Code", "Project", "Vault")
        Destination.PROJECT -> listOf("All", "Active", "Paused", "Vault", "Archive")
        Destination.SETTINGS -> listOf("All", "Theme", "Privacy", "Storage", "About")
    }
    androidx.compose.foundation.lazy.LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        items(filters.size) { index ->
            FilterChip(
                selected = selected == filters[index],
                onClick = { onSelect(filters[index]) },
                label = { Text(filters[index], maxLines = 1) }
            )
        }
    }
}

@Composable
private fun HomeContent(query: String) {
    val notes = sampleNotes.filter { it.title.contains(query, true) || it.preview.contains(query, true) }
    LazyVerticalGrid(
        columns = GridCells.Adaptive(minSize = 104.dp),
        modifier = Modifier.fillMaxSize(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(9.dp)
    ) {
        items(notes) { note ->
            Column(
                Modifier.rotate(if (note.title.length % 2 == 0) -.6f else .6f)
                    .background(note.color, RoundedCornerShape(3.dp))
                    .border(1.dp, PaperPalette.Ink.copy(alpha = .08f), RoundedCornerShape(3.dp))
                    .padding(9.dp)
                    .height(112.dp)
                    .clickable { },
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                Column {
                    Text(note.title, fontWeight = FontWeight.Bold, maxLines = 2, overflow = TextOverflow.Ellipsis, color = PaperPalette.Ink)
                    Spacer(Modifier.height(4.dp))
                    Text(note.preview, style = MaterialTheme.typography.bodySmall, maxLines = 3, overflow = TextOverflow.Ellipsis, color = PaperPalette.Ink)
                }
                Text(note.tag, style = MaterialTheme.typography.labelSmall, color = PaperPalette.Ink,
                    modifier = Modifier.background(PaperPalette.Surface.copy(alpha = .7f), CircleShape).padding(horizontal = 7.dp, vertical = 2.dp))
            }
        }
    }
}

@Composable
private fun TodoContent(query: String) {
    val tasks = listOf("buy cardstock" to "9AM", "sketch layout" to "Today", "email Mia re: zine" to "P1",
        "review print proofs" to "Done", "call print shop" to "12PM", "prep paper samples" to "P2",
        "scan cover sketches" to "Today", "draft newsletter" to "Work", "update task tracker" to "P3")
        .filter { it.first.contains(query, true) }
    LazyColumn(verticalArrangement = Arrangement.spacedBy(7.dp)) {
        items(tasks.size) { index ->
            val item = tasks[index]
            var checked by remember(item.first) { mutableStateOf(item.second == "Done") }
            Row(
                Modifier.fillMaxWidth().height(44.dp)
                    .background(listOf(PaperPalette.Coral, PaperPalette.Mustard, PaperPalette.Surface, PaperPalette.Teal)[index % 4], RoundedCornerShape(3.dp))
                    .clickable { checked = !checked }.padding(horizontal = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(if (checked) "☑" else "□", style = MaterialTheme.typography.titleMedium)
                Spacer(Modifier.width(9.dp))
                Text(item.first, Modifier.weight(1f), maxLines = 1, overflow = TextOverflow.Ellipsis,
                    color = PaperPalette.Ink, fontWeight = FontWeight.Medium)
                Text(if (checked) "Done" else item.second, style = MaterialTheme.typography.labelSmall,
                    modifier = Modifier.background(PaperPalette.Surface.copy(alpha = .75f), RoundedCornerShape(6.dp)).padding(horizontal = 7.dp, vertical = 4.dp))
            }
        }
    }
}

@Composable
private fun EditorContent() {
    var title by remember { mutableStateOf("Sprint Notes") }
    var body by remember { mutableStateOf("☑ review PRs\n☑ test offline sync\n□ refactor db\n\nval offline = true\n// sync state") }
    Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Column(Modifier.fillMaxWidth().weight(1f).background(PaperPalette.Surface, RoundedCornerShape(4.dp))
            .border(1.dp, PaperPalette.DarkShadow.copy(alpha = .35f)).padding(14.dp)) {
            Text(" #kotlin     #ui ", color = PaperPalette.Teal, fontWeight = FontWeight.SemiBold)
            OutlinedTextField(title, { title = it }, Modifier.fillMaxWidth(), singleLine = true, label = { Text("Title") })
            Spacer(Modifier.height(8.dp))
            OutlinedTextField(body, { body = it }, Modifier.fillMaxSize(), label = { Text("Write your draft...") })
        }
        Row(Modifier.fillMaxWidth().background(PaperPalette.Surface, CircleShape).padding(7.dp), horizontalArrangement = Arrangement.SpaceEvenly) {
            listOf("B", "I", "H", "☷", "</>", "▣", "↶", "↷").forEach { TextButton(onClick = {}) { Text(it, fontWeight = FontWeight.Bold) } }
        }
    }
}

@Composable
private fun ProjectContent(query: String) {
    val folders = listOf("App UI" to "14", "Writing" to "8", "Kotlin" to "22", "ESP32" to "5", "Study" to "9", "Ideas" to "11")
        .filter { it.first.contains(query, true) }
    Column(Modifier.fillMaxSize()) {
        androidx.compose.foundation.lazy.grid.LazyVerticalGrid(
            columns = GridCells.Fixed(3), modifier = Modifier.weight(1f),
            horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            items(folders) { folder ->
                Column(Modifier.height(82.dp).background(
                    when (folder.first) { "App UI" -> PaperPalette.Mustard; "Writing", "Ideas" -> PaperPalette.Coral; "Kotlin" -> PaperPalette.Teal; else -> PaperPalette.Surface },
                    RoundedCornerShape(topStart = 4.dp, topEnd = 8.dp, bottomEnd = 5.dp, bottomStart = 5.dp)
                ).padding(10.dp), verticalArrangement = Arrangement.SpaceBetween) {
                    Text(folder.first, fontWeight = FontWeight.Bold)
                    Text("• ${folder.second}", color = PaperPalette.MutedInk)
                    Box(Modifier.fillMaxWidth(.75f).height(5.dp).background(PaperPalette.Ink.copy(alpha = .18f), CircleShape))
                }
            }
        }
        Row(Modifier.fillMaxWidth().background(PaperPalette.Vault, RoundedCornerShape(4.dp)).padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Default.Lock, contentDescription = null, tint = PaperPalette.Surface)
            Text("  Encrypted Vault  •  3", color = PaperPalette.Surface, fontWeight = FontWeight.Bold)
        }
        Spacer(Modifier.height(10.dp))
        Text("Recent Files", fontWeight = FontWeight.Bold)
        Text("▤  Draft_Ch2.md                                  2h ago\n▤  UI_spec_v2                                      4h ago",
            Modifier.fillMaxWidth().background(PaperPalette.Surface, RoundedCornerShape(5.dp)).padding(10.dp))
    }
}

@Composable
private fun SettingsContent(query: String) {
    var tilt by remember { mutableStateOf(true) }
    var dense by remember { mutableStateOf(false) }
    var haptics by remember { mutableStateOf(true) }
    var biometric by remember { mutableStateOf(false) }
    var hidePreviews by remember { mutableStateOf(false) }
    Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(9.dp)) {
        SettingsPanel("Appearance", PaperPalette.Mustard) {
            Text("Light             Paper             AMOLED", fontWeight = FontWeight.Medium)
            SettingToggle("Card Tilt", tilt) { tilt = it }
            SettingToggle("Dense Grid", dense) { dense = it }
            SettingToggle("Haptics", haptics) { haptics = it }
        }
        SettingsPanel("Privacy & Vault", PaperPalette.Teal) {
            SettingToggle("Biometric Lock", biometric) { biometric = it }
            SettingToggle("Hide Previews", hidePreviews) { hidePreviews = it }
            Text("Auto-lock:                                      1m")
        }
        SettingsPanel("Offline & Backup", PaperPalette.Coral) {
            Text("42 notes  •  3.8 MB")
            Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                listOf("Export .md", "JSON", "Backup", "Restore").forEach { TextButton(onClick = {}) { Text(it) } }
            }
        }
        SettingsPanel("System", PaperPalette.Surface) {
            Text("Local FTS Index                                  ON")
            Text("Version                                             v1.0")
        }
    }
}

@Composable
private fun SettingsPanel(title: String, color: Color, content: @Composable ColumnScope.() -> Unit) {
    Column(Modifier.fillMaxWidth().background(color, RoundedCornerShape(4.dp)).padding(horizontal = 12.dp, vertical = 8.dp)) {
        Text(title, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleMedium)
        content()
    }
}

@Composable
private fun SettingToggle(label: String, checked: Boolean, onChecked: (Boolean) -> Unit) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Text(label, Modifier.weight(1f))
        Switch(checked = checked, onCheckedChange = onChecked)
    }
}

@Composable
private fun BottomNavigation(selected: Destination, onSelect: (Destination) -> Unit) {
    NavigationBar(containerColor = PaperPalette.Surface, windowInsets = WindowInsets.navigationBars) {
        Destination.entries.forEach { destination ->
            NavigationBarItem(
                selected = selected == destination,
                onClick = { onSelect(destination) },
                icon = {
                    if (destination == Destination.CREATE) {
                        Box(Modifier.size(48.dp).background(PaperPalette.Coral, CircleShape), contentAlignment = Alignment.Center) {
                            Icon(Icons.Default.NoteAdd, contentDescription = "Create", tint = PaperPalette.Ink)
                        }
                    } else {
                        val icon = when (destination) {
                            Destination.HOME -> Icons.Default.Home
                            Destination.TODO -> Icons.Default.CheckBox
                            Destination.PROJECT -> Icons.Default.Briefcase
                            Destination.SETTINGS -> Icons.Default.Settings
                            Destination.CREATE -> Icons.Default.NoteAdd
                        }
                        Icon(icon, contentDescription = destination.label)
                    }
                },
                label = { Text(destination.label) },
                alwaysShowLabel = true
            )
        }
    }
}
