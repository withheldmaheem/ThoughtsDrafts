package com.marufallammahim.thoughtsdrafts.ui

import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.lifecycleScope
import com.marufallammahim.thoughtsdrafts.data.NoteEntity
import com.marufallammahim.thoughtsdrafts.data.NotesDatabase
import com.marufallammahim.thoughtsdrafts.data.AppPreferences
import com.marufallammahim.thoughtsdrafts.data.UserPreferences
import com.marufallammahim.thoughtsdrafts.media.StickyNoteWidgetProvider
import com.marufallammahim.thoughtsdrafts.media.WidgetRequestCodes
import com.marufallammahim.thoughtsdrafts.ui.theme.PaperTheme
import com.marufallammahim.thoughtsdrafts.ui.theme.ThoughtsDraftsTheme
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class StickyNoteWidgetConfigureActivity : ComponentActivity() {
    private var notes by mutableStateOf<List<NoteEntity>>(emptyList())
    private var preferences by mutableStateOf(AppPreferences(hidePreviews = true))

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val widgetId = intent.getIntExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, AppWidgetManager.INVALID_APPWIDGET_ID)
        val provider = ComponentName(this, StickyNoteWidgetProvider::class.java)
        val ownedWidgetIds = AppWidgetManager.getInstance(this).getAppWidgetIds(provider)
        if (!WidgetRequestCodes.ownsWidget(widgetId, ownedWidgetIds)) {
            setResult(RESULT_CANCELED)
            finish()
            return
        }
        setResult(RESULT_CANCELED)
        lifecycleScope.launch {
            UserPreferences(applicationContext).preferences.collect { preferences = it }
        }
        lifecycleScope.launch {
            notes = withContext(Dispatchers.IO) {
                NotesDatabase.get(applicationContext).notesDao().exportNotes().filterNot { it.archived }
            }
        }
        setContent {
            ThoughtsDraftsTheme(
                theme = runCatching { PaperTheme.valueOf(preferences.theme) }.getOrDefault(PaperTheme.PAPER),
                fontScale = preferences.fontScale,
                hapticsEnabled = preferences.haptics
            ) {
                Surface {
                    Column(Modifier.fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("Choose a sticky note", style = MaterialTheme.typography.titleLarge)
                        Text("Only regular notes are listed. Vault notes are not available to widgets.", style = MaterialTheme.typography.bodySmall)
                        if (notes.isEmpty()) Text("No regular notes yet. Create one first.")
                        LazyColumn {
                            itemsIndexed(notes, key = { _, note -> note.id }) { index, note ->
                                TextButton(onClick = {
                                    getSharedPreferences("thoughtsdrafts_sticky_widgets", MODE_PRIVATE)
                                        .edit().putString("note_$widgetId", note.id).apply()
                                    StickyNoteWidgetProvider.refreshOne(this@StickyNoteWidgetConfigureActivity, widgetId)
                                    setResult(RESULT_OK, intent.putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, widgetId))
                                    finish()
                                }, modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)) {
                                    Column(Modifier.fillMaxWidth()) {
                                        Text(
                                            if (preferences.hidePreviews) "Private note ${index + 1}" else NotePresentation.homeCardTitle(note.title, note.body),
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                        Text(
                                            if (preferences.hidePreviews) "Preview hidden by privacy settings" else NotePresentation.homePreview(note.body).take(90),
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
