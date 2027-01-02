package com.marufallammahim.thoughtsdrafts.media

import com.marufallammahim.thoughtsdrafts.data.RichNoteDocument

data class SafePreview(val title: String, val body: String)

object ReminderPrivacy {
    fun isCurrentReminder(
        archived: Boolean,
        reminderAt: Long?,
        scheduledAt: Long,
        now: Long
    ): Boolean = !archived &&
        reminderAt != null &&
        reminderAt == scheduledAt &&
        reminderAt <= now + 60_000L

    fun notificationPreview(hidePreviews: Boolean, title: String, body: String): SafePreview {
        if (hidePreviews) return SafePreview("ThoughtsDrafts Reminder", "Open app to view note")
        val snippet = RichNoteDocument.toPlainText(body).lineSequence().firstOrNull { it.isNotBlank() }?.take(120).orEmpty()
        return SafePreview(title.ifBlank { "Note reminder" }, snippet.ifBlank { "You asked to be reminded about this note." })
    }

    fun widgetPreview(hidePreviews: Boolean, title: String, body: String): SafePreview =
        if (hidePreviews) SafePreview("ThoughtsDrafts Note", "Preview hidden for privacy")
        else SafePreview(title.ifBlank { "Untitled" }, RichNoteDocument.toPlainText(body).lineSequence().firstOrNull { it.isNotBlank() }?.take(220).orEmpty())
}
