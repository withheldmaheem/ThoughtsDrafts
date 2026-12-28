package com.marufallammahim.thoughtsdrafts.media

import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.marufallammahim.thoughtsdrafts.MainActivity
import com.marufallammahim.thoughtsdrafts.R
import com.marufallammahim.thoughtsdrafts.data.NotesDatabase
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

/** Device-local reminders. Inexact alarms are the safe default; exact alarms are opt-in. */
class ReminderScheduler(context: Context) {
    private val appContext = context.applicationContext
    private val alarmManager = appContext.getSystemService(Context.ALARM_SERVICE) as AlarmManager

    fun scheduleReminder(noteId: String, title: String, triggerAtMillis: Long) {
        require(noteId.isNotBlank()) { "A note id is required" }
        require(title.isNotBlank()) { "A reminder title is required" }
        val pendingIntent = reminderPendingIntent(noteId, title)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && alarmManager.canScheduleExactAlarms()) {
            alarmManager.setExactAndAllowWhileIdle(
                AlarmManager.RTC_WAKEUP,
                triggerAtMillis,
                pendingIntent
            )
        } else {
            alarmManager.setAndAllowWhileIdle(
                AlarmManager.RTC_WAKEUP,
                triggerAtMillis,
                pendingIntent
            )
        }
    }

    fun cancelReminder(noteId: String) {
        if (noteId.isBlank()) return
        val pendingIntent = reminderPendingIntent(noteId, "")
        alarmManager.cancel(pendingIntent)
        pendingIntent.cancel()
    }

    private fun reminderPendingIntent(noteId: String, title: String): PendingIntent {
        val intent = Intent(appContext, ReminderReceiver::class.java).apply {
            action = ACTION_SHOW_REMINDER
            putExtra(EXTRA_NOTE_ID, noteId)
            putExtra(EXTRA_TITLE, title)
        }
        return PendingIntent.getBroadcast(
            appContext,
            noteId.hashCode(),
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

    companion object {
        const val CHANNEL_ID = "note_reminders"
        const val ACTION_SHOW_REMINDER = "com.marufallammahim.thoughtsdrafts.SHOW_NOTE_REMINDER"
        const val EXTRA_NOTE_ID = "extra_note_id"
        const val EXTRA_TITLE = "extra_note_title"

        fun ensureNotificationChannel(context: Context) {
            if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
            val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            val channel = NotificationChannel(
                CHANNEL_ID,
                "Note Reminders",
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = "Local reminders for your notes"
            }
            manager.createNotificationChannel(channel)
        }
    }
}

class ReminderReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != ReminderScheduler.ACTION_SHOW_REMINDER) return
        val noteId = intent.getStringExtra(ReminderScheduler.EXTRA_NOTE_ID) ?: return
        val fallbackTitle = intent.getStringExtra(ReminderScheduler.EXTRA_TITLE).orEmpty()
        val pendingResult = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val note = runCatching {
                    NotesDatabase.get(context).notesDao().getNote(noteId)
                }.getOrNull() ?: return@launch
                if (note.archived || note.reminderAt == null) return@launch
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                    ContextCompat.checkSelfPermission(
                        context,
                        android.Manifest.permission.POST_NOTIFICATIONS
                    ) != PackageManager.PERMISSION_GRANTED
                ) return@launch

                ReminderScheduler.ensureNotificationChannel(context)
                val openIntent = Intent(context, MainActivity::class.java).apply {
                    flags = Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
                    putExtra(ReminderScheduler.EXTRA_NOTE_ID, noteId)
                }
                val contentIntent = PendingIntent.getActivity(
                    context,
                    noteId.hashCode(),
                    openIntent,
                    PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                )
                val snippet = note.body.lineSequence().firstOrNull { it.isNotBlank() }
                    ?.take(120).orEmpty()
                val title = note.title.ifBlank { fallbackTitle.ifBlank { "Note reminder" } }
                val notification = NotificationCompat.Builder(context, ReminderScheduler.CHANNEL_ID)
                    .setSmallIcon(R.drawable.ic_launcher_foreground)
                    .setContentTitle(title)
                    .setContentText(snippet.ifBlank { "You asked to be reminded about this note." })
                    .setStyle(NotificationCompat.BigTextStyle().bigText(snippet.ifBlank {
                        "You asked to be reminded about this note."
                    }))
                    .setContentIntent(contentIntent)
                    .setAutoCancel(true)
                    .setPriority(NotificationCompat.PRIORITY_HIGH)
                    .build()
                NotificationManagerCompat.from(context).notify(
                    noteId.hashCode() and Int.MAX_VALUE,
                    notification
                )
            } finally {
                pendingResult.finish()
            }
        }
    }
}
