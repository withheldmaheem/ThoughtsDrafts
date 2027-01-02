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
import com.marufallammahim.thoughtsdrafts.diagnostics.AppDiagnostics
import kotlinx.coroutines.CancellationException
import com.marufallammahim.thoughtsdrafts.data.NotesDatabase
import com.marufallammahim.thoughtsdrafts.data.UserPreferences
import kotlinx.coroutines.flow.first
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
        val pendingIntent = requireNotNull(reminderPendingIntent(noteId, title, triggerAtMillis)) {
            "Could not create reminder PendingIntent"
        }
        try {
            val exactAllowed = Build.VERSION.SDK_INT < Build.VERSION_CODES.S ||
                alarmManager.canScheduleExactAlarms()
            if (exactAllowed) {
                alarmManager.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAtMillis, pendingIntent)
            } else {
                // Android 12+ can revoke special exact-alarm access. Keep reminders functional
                // with an inexact idle-compatible fallback until the user grants access.
                alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAtMillis, pendingIntent)
                AppDiagnostics.recordEvent("Reminder", "Exact alarm access unavailable; scheduled inexact fallback")
            }
            AppDiagnostics.recordEvent("Reminder", "Scheduled local reminder")
        } catch (error: Exception) {
            AppDiagnostics.recordError("Reminder", "Could not schedule local reminder", error)
        }
    }

    fun cancelReminder(noteId: String) {
        if (noteId.isBlank()) return
        try {
            val pendingIntent = reminderPendingIntent(
                noteId,
                "",
                0L,
                PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE
            ) ?: return
            alarmManager.cancel(pendingIntent)
            pendingIntent.cancel()
            AppDiagnostics.recordEvent("Reminder", "Cancelled local reminder")
        } catch (error: Exception) {
            AppDiagnostics.recordError("Reminder", "Could not cancel local reminder", error)
        }
    }

    private fun reminderPendingIntent(
        noteId: String,
        title: String,
        scheduledAt: Long,
        flags: Int = PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
    ): PendingIntent? {
        val intent = Intent(appContext, ReminderReceiver::class.java).apply {
            action = ACTION_SHOW_REMINDER
            putExtra(EXTRA_NOTE_ID, noteId)
            putExtra(EXTRA_TITLE, title)
            putExtra(EXTRA_SCHEDULED_AT, scheduledAt)
        }
        return PendingIntent.getBroadcast(
            appContext,
            requestCode(appContext, noteId),
            intent,
            flags
        )
    }

    companion object {
        const val CHANNEL_ID = "note_reminders"
        const val ACTION_SHOW_REMINDER = "com.marufallammahim.thoughtsdrafts.SHOW_NOTE_REMINDER"
        const val EXTRA_NOTE_ID = "extra_note_id"
        const val EXTRA_TITLE = "extra_note_title"
        const val EXTRA_SCHEDULED_AT = "extra_scheduled_at"

        fun requestCode(context: Context, noteId: String): Int {
            val prefs = context.applicationContext.getSharedPreferences("reminder_pending_intents", Context.MODE_PRIVATE)
            return synchronized(prefs) {
                val existing = prefs.getInt(noteId, -1)
                if (existing > 0) existing else {
                    val next = prefs.getInt("next_request_code", 1).coerceAtLeast(1)
                    prefs.edit().putInt(noteId, next).putInt("next_request_code", if (next == Int.MAX_VALUE) 1 else next + 1).commit()
                    next
                }
            }
        }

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
        val scheduledAt = intent.getLongExtra(ReminderScheduler.EXTRA_SCHEDULED_AT, -1L)
        if (scheduledAt < 0L) return
        val pendingResult = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val note = runCatching {
                    NotesDatabase.get(context).notesDao().getNote(noteId)
                }.getOrNull() ?: return@launch
                val now = System.currentTimeMillis()
                if (!ReminderPrivacy.isCurrentReminder(note.archived, note.reminderAt, scheduledAt, now)) return@launch
                val hidePreviews = runCatching {
                    UserPreferences(context.applicationContext).preferences.first().hidePreviews
                }.getOrDefault(true)
                if (!NotificationManagerCompat.from(context).areNotificationsEnabled()) return@launch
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
                    ReminderScheduler.requestCode(context, noteId),
                    openIntent,
                    PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                )
                val preview = ReminderPrivacy.notificationPreview(
                    hidePreviews = hidePreviews,
                    title = note.title.ifBlank { fallbackTitle.ifBlank { "Note reminder" } },
                    body = note.body
                )
                val notificationBuilder = NotificationCompat.Builder(context, ReminderScheduler.CHANNEL_ID)
                    .setSmallIcon(R.drawable.ic_notification_note)
                    .setContentTitle(preview.title)
                    .setContentText(preview.body)
                    .setStyle(NotificationCompat.BigTextStyle().bigText(preview.body))
                    .setContentIntent(contentIntent)
                    .setAutoCancel(true)
                    .setPriority(NotificationCompat.PRIORITY_HIGH)
                    .setVisibility(if (hidePreviews) NotificationCompat.VISIBILITY_PRIVATE else NotificationCompat.VISIBILITY_PUBLIC)
                if (hidePreviews) {
                    val publicVersion = NotificationCompat.Builder(context, ReminderScheduler.CHANNEL_ID)
                        .setSmallIcon(R.drawable.ic_notification_note)
                        .setContentTitle("ThoughtsDrafts Reminder")
                        .setContentText("Open app to view note")
                        .build()
                    notificationBuilder.setPublicVersion(publicVersion)
                }
                val notification = notificationBuilder.build()
                NotificationManagerCompat.from(context).notify(
                    ReminderScheduler.requestCode(context, noteId),
                    notification
                )
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (error: Exception) {
                AppDiagnostics.recordError("ReminderReceiver", "Could not deliver local reminder", error)
            } finally {
                pendingResult.finish()
            }
        }
    }
}

/** Recreates future note alarms after Android clears alarms during device shutdown. */
class ReminderBootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action !in setOf(
                Intent.ACTION_BOOT_COMPLETED,
                Intent.ACTION_MY_PACKAGE_REPLACED,
                AlarmManager.ACTION_SCHEDULE_EXACT_ALARM_PERMISSION_STATE_CHANGED
            )
        ) return
        val pendingResult = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val scheduler = ReminderScheduler(context)
                val futureNotes = NotesDatabase.get(context).notesDao()
                    .getFutureReminders(System.currentTimeMillis())
                futureNotes.forEach { note ->
                    val trigger = note.reminderAt ?: return@forEach
                    scheduler.scheduleReminder(note.id, note.title.ifBlank { "Note reminder" }, trigger)
                }
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (error: Exception) {
                AppDiagnostics.recordError("ReminderBootReceiver", "Could not restore reminder alarms", error)
            } finally {
                pendingResult.finish()
            }
        }
    }
}
