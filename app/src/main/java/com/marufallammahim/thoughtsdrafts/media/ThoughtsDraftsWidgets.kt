package com.marufallammahim.thoughtsdrafts.media

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.widget.RemoteViews
import com.marufallammahim.thoughtsdrafts.MainActivity
import com.marufallammahim.thoughtsdrafts.R
import com.marufallammahim.thoughtsdrafts.data.NotesDatabase
import com.marufallammahim.thoughtsdrafts.security.VaultSession
import com.marufallammahim.thoughtsdrafts.ui.NoteColorPalette
import com.marufallammahim.thoughtsdrafts.ui.NotePresentation
import com.marufallammahim.thoughtsdrafts.ui.StickyNoteWidgetConfigureActivity
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

class QuickCaptureWidgetProvider : AppWidgetProvider() {
    override fun onUpdate(context: Context, manager: AppWidgetManager, ids: IntArray) {
        ids.forEach { id ->
            val views = RemoteViews(context.packageName, R.layout.widget_quick_capture)
            views.setOnClickPendingIntent(R.id.widget_add_note, actionIntent(context, id, "NOTE"))
            views.setOnClickPendingIntent(R.id.widget_add_voice, actionIntent(context, id, "VOICE"))
            views.setOnClickPendingIntent(R.id.widget_add_expense, actionIntent(context, id, "EXPENSE"))
            manager.updateAppWidget(id, views)
        }
    }

    private fun actionIntent(context: Context, widgetId: Int, action: String): PendingIntent {
        val intent = Intent(context, MainActivity::class.java)
            .putExtra(MainActivity.EXTRA_WIDGET_ACTION, action)
            .addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP)
        return PendingIntent.getActivity(context, widgetId * 10 + action.hashCode(), intent, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
    }
}

class StickyNoteWidgetProvider : AppWidgetProvider() {
    override fun onUpdate(context: Context, manager: AppWidgetManager, ids: IntArray) {
        ids.forEach { updateOne(context, it) }
    }

    companion object {
        private const val PREFS = "thoughtsdrafts_sticky_widgets"

        @JvmStatic fun refresh(context: Context) {
            val manager = AppWidgetManager.getInstance(context)
            val ids = manager.getAppWidgetIds(ComponentName(context, StickyNoteWidgetProvider::class.java))
            ids.forEach { updateOne(context, it) }
        }

        @JvmStatic fun refreshOne(context: Context, appWidgetId: Int) = updateOne(context, appWidgetId)

        private fun updateOne(context: Context, appWidgetId: Int) {
            val pending = goAsyncFor(context)
            CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
                try {
                    val preferences = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
                    val noteId = preferences.getString("note_$appWidgetId", null)
                    // NotesDao only reads the public notes table. Vault ciphertext is stored
                    // separately and is never queried or rendered by this widget.
                    val note = noteId?.let { NotesDatabase.get(context).notesDao().getNote(it) }?.takeUnless { it.archived }
                    val views = RemoteViews(context.packageName, R.layout.widget_sticky_note)
                    if (note == null) {
                        views.setTextViewText(R.id.widget_sticky_title, "Tap to choose a note")
                        views.setTextViewText(R.id.widget_sticky_body, "Keep one thought close.")
                        views.setInt(R.id.widget_sticky_root, "setBackgroundColor", Color.rgb(250, 244, 225))
                        views.setTextColor(R.id.widget_sticky_title, Color.rgb(31, 31, 28))
                        views.setTextColor(R.id.widget_sticky_body, Color.rgb(66, 66, 62))
                        views.setOnClickPendingIntent(R.id.widget_sticky_root, configureIntent(context, appWidgetId))
                    } else {
                        val selection = NoteColorPalette.decode(note.paperColorKey)
                        val bgHex = NoteColorPalette.backgroundHex(selection.backgroundKey) ?: "#FAF4E1"
                        val textHex = NoteColorPalette.textHex(selection.textKey, bgHex)
                        views.setTextViewText(R.id.widget_sticky_title, NotePresentation.homeCardTitle(note.title, note.body))
                        views.setTextViewText(R.id.widget_sticky_body, NotePresentation.homePreview(note.body).take(220))
                        views.setInt(R.id.widget_sticky_root, "setBackgroundColor", Color.parseColor(bgHex))
                        views.setTextColor(R.id.widget_sticky_title, Color.parseColor(textHex))
                        views.setTextColor(R.id.widget_sticky_body, Color.parseColor(textHex))
                        val open = Intent(context, MainActivity::class.java)
                            .putExtra(ReminderScheduler.EXTRA_NOTE_ID, note.id)
                            .addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP)
                        views.setOnClickPendingIntent(R.id.widget_sticky_root, PendingIntent.getActivity(context, 4000 + appWidgetId, open, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE))
                    }
                    AppWidgetManager.getInstance(context).updateAppWidget(appWidgetId, views)
                } finally {
                    pending.finish()
                }
            }
        }

        private fun configureIntent(context: Context, appWidgetId: Int): PendingIntent {
            val intent = Intent(context, StickyNoteWidgetConfigureActivity::class.java)
                .putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, appWidgetId)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            return PendingIntent.getActivity(context, 3000 + appWidgetId, intent, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
        }

        private fun goAsyncFor(context: Context): android.content.BroadcastReceiver.PendingResult {
            // A receiver instance is required by BroadcastReceiver.goAsync; dispatch through a
            // temporary provider instance so the pending result is finished after the IO work.
            return StickyNoteWidgetProvider().goAsync()
        }
    }
}
