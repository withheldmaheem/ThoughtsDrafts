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
import com.marufallammahim.thoughtsdrafts.diagnostics.AppDiagnostics
import kotlinx.coroutines.CancellationException
import com.marufallammahim.thoughtsdrafts.data.NotesDatabase
import com.marufallammahim.thoughtsdrafts.data.UserPreferences
import kotlinx.coroutines.flow.first
import com.marufallammahim.thoughtsdrafts.ui.NoteColorPalette
import com.marufallammahim.thoughtsdrafts.ui.NotePresentation
import com.marufallammahim.thoughtsdrafts.ui.StickyNoteWidgetConfigureActivity
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

internal data class WidgetThemeColors(val background: Int, val ink: Int, val mutedInk: Int)

internal object WidgetThemePalette {
    val Light = WidgetThemeColors(0xFFFFFFFF.toInt(), 0xFF252522.toInt(), 0xFF62625D.toInt())
    val Paper = WidgetThemeColors(0xFFEEEDE7.toInt(), 0xFF252522.toInt(), 0xFF62625D.toInt())
    val Amoled = WidgetThemeColors(0xFF141414.toInt(), 0xFFF4F2EA.toInt(), 0xFFB7B7B0.toInt())

    fun forTheme(theme: String): WidgetThemeColors = when (theme.uppercase()) {
        "LIGHT" -> Light
        "AMOLED" -> Amoled
        else -> Paper
    }
}

internal object WidgetRequestCodes {
    fun quickCapture(widgetId: Int, action: String): Int {
        val index = when (action) { "NOTE" -> 0; "VOICE" -> 1; "EXPENSE" -> 2; else -> 0 }
        return widgetId.coerceAtLeast(0) * 10 + index
    }
    fun stickyPreferenceKey(widgetId: Int): String = "note_$widgetId"
    fun ownsWidget(widgetId: Int, providerWidgetIds: IntArray): Boolean =
        widgetId != AppWidgetManager.INVALID_APPWIDGET_ID && providerWidgetIds.contains(widgetId)
}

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
        return PendingIntent.getActivity(context, WidgetRequestCodes.quickCapture(widgetId, action), intent, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
    }
}

class StickyNoteWidgetProvider : AppWidgetProvider() {
    override fun onDeleted(context: Context, appWidgetIds: IntArray) {
        super.onDeleted(context, appWidgetIds)
        context.getSharedPreferences("thoughtsdrafts_sticky_widgets", Context.MODE_PRIVATE).edit().apply {
            appWidgetIds.forEach { remove(WidgetRequestCodes.stickyPreferenceKey(it)) }
        }.apply()
    }

    override fun onUpdate(context: Context, manager: AppWidgetManager, ids: IntArray) {
        val pending = goAsync()
        CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
            try { ids.forEach { updateOneNow(context, it) } }
            catch (cancelled: CancellationException) { throw cancelled }
            catch (error: Exception) { AppDiagnostics.recordError("Widget", "Widget refresh failed", error) }
            finally { pending.finish() }
        }
    }

    companion object {
        private const val PREFS = "thoughtsdrafts_sticky_widgets"

        @JvmStatic fun refresh(context: Context) {
            val manager = AppWidgetManager.getInstance(context)
            val ids = manager.getAppWidgetIds(ComponentName(context, StickyNoteWidgetProvider::class.java))
            CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
                try { ids.forEach { updateOneNow(context, it) } }
                catch (cancelled: CancellationException) { throw cancelled }
                catch (error: Exception) { AppDiagnostics.recordError("Widget", "Widget refresh failed", error) }
            }
        }

        @JvmStatic fun refreshOne(context: Context, appWidgetId: Int) {
            CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
                try { updateOneNow(context, appWidgetId) }
                catch (cancelled: CancellationException) { throw cancelled }
                catch (error: Exception) { AppDiagnostics.recordError("Widget", "Single widget refresh failed", error) }
            }
        }

        private suspend fun updateOneNow(context: Context, appWidgetId: Int) {
            val manager = AppWidgetManager.getInstance(context)
            val preferences = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            if (!WidgetRequestCodes.ownsWidget(
                    appWidgetId,
                    manager.getAppWidgetIds(ComponentName(context, StickyNoteWidgetProvider::class.java))
                )
            ) {
                preferences.edit().remove(WidgetRequestCodes.stickyPreferenceKey(appWidgetId)).apply()
                return
            }
            val noteId = preferences.getString(WidgetRequestCodes.stickyPreferenceKey(appWidgetId), null)
            val appPreferences = try {
                UserPreferences(context.applicationContext).preferences.first()
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (error: Exception) {
                AppDiagnostics.recordError("Widget", "Could not read widget preferences", error)
                null
            }
            val hidePreviews = appPreferences?.hidePreviews ?: true
            val themeColors = WidgetThemePalette.forTheme(appPreferences?.theme ?: "PAPER")
            // NotesDao reads only the public notes table; Vault ciphertext is never queried.
            val note = noteId?.let { NotesDatabase.get(context).notesDao().getNote(it) }?.takeUnless { it.archived }
            val views = RemoteViews(context.packageName, R.layout.widget_sticky_note)
            if (hidePreviews && note != null) {
                views.setTextViewText(R.id.widget_sticky_title, "ThoughtsDrafts Note")
                views.setTextViewText(R.id.widget_sticky_body, "Preview hidden for privacy")
                views.setInt(R.id.widget_sticky_root, "setBackgroundColor", themeColors.background)
                views.setTextColor(R.id.widget_sticky_title, themeColors.ink)
                views.setTextColor(R.id.widget_sticky_body, themeColors.mutedInk)
                views.setOnClickPendingIntent(R.id.widget_sticky_root, openNoteIntent(context, appWidgetId, note.id))
            } else if (note == null) {
                views.setTextViewText(R.id.widget_sticky_title, "Tap to choose a note")
                views.setTextViewText(R.id.widget_sticky_body, "Keep one thought close.")
                views.setInt(R.id.widget_sticky_root, "setBackgroundColor", themeColors.background)
                views.setTextColor(R.id.widget_sticky_title, themeColors.ink)
                views.setTextColor(R.id.widget_sticky_body, themeColors.mutedInk)
                views.setOnClickPendingIntent(R.id.widget_sticky_root, configureIntent(context, appWidgetId))
            } else {
                val selection = NoteColorPalette.decode(note.paperColorKey)
                val bgHex = NoteColorPalette.backgroundHex(selection.backgroundKey) ?: "#FAF4E1"
                val textHex = NoteColorPalette.textHex(selection.textKey, bgHex)
                views.setTextViewText(R.id.widget_sticky_title, NotePresentation.homeCardTitle(note.title, note.body))
                views.setTextViewText(R.id.widget_sticky_body, NotePresentation.homePreview(note.body).take(220))
                views.setInt(R.id.widget_sticky_root, "setBackgroundColor", parseColorOr(bgHex, Color.rgb(250, 244, 225)))
                views.setTextColor(R.id.widget_sticky_title, parseColorOr(textHex, Color.rgb(31, 31, 28)))
                views.setTextColor(R.id.widget_sticky_body, parseColorOr(textHex, Color.rgb(31, 31, 28)))
                views.setOnClickPendingIntent(R.id.widget_sticky_root, openNoteIntent(context, appWidgetId, note.id))
            }
            AppWidgetManager.getInstance(context).updateAppWidget(appWidgetId, views)
        }

        private fun parseColorOr(hex: String, fallback: Int): Int =
            try { Color.parseColor(hex) } catch (_: IllegalArgumentException) { fallback }

        private fun openNoteIntent(context: Context, appWidgetId: Int, noteId: String): PendingIntent {
            val intent = Intent(context, MainActivity::class.java)
                .putExtra(ReminderScheduler.EXTRA_NOTE_ID, noteId)
                .addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP)
            return PendingIntent.getActivity(context, 4000 + appWidgetId, intent, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
        }

        private fun configureIntent(context: Context, appWidgetId: Int): PendingIntent {
            val intent = Intent(context, StickyNoteWidgetConfigureActivity::class.java)
                .putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, appWidgetId)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            return PendingIntent.getActivity(context, 3000 + appWidgetId, intent, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
        }
    }
}
