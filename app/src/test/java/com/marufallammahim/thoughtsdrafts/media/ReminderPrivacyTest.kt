package com.marufallammahim.thoughtsdrafts.media

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ReminderPrivacyTest {
    @Test fun staleAndEarlyAlarmsAreRejected() {
        assertFalse(ReminderPrivacy.isCurrentReminder(false, 10_000L, 9_000L, 10_000L))
        assertFalse(ReminderPrivacy.isCurrentReminder(true, 10_000L, 10_000L, 10_000L))
        assertFalse(ReminderPrivacy.isCurrentReminder(false, null, 10_000L, 10_000L))
        assertFalse(ReminderPrivacy.isCurrentReminder(false, 70_001L, 70_001L, 10_000L))
        assertTrue(ReminderPrivacy.isCurrentReminder(false, 70_000L, 70_000L, 10_000L))
        assertTrue(ReminderPrivacy.isCurrentReminder(false, 9_000L, 9_000L, 10_000L))
    }

    @Test fun reminderPreviewIsRedactedWhenHidePreviewsEnabled() {
        assertEquals(
            SafePreview("ThoughtsDrafts Reminder", "Open app to view note"),
            ReminderPrivacy.notificationPreview(true, "Private title", "Private body")
        )
    }

    @Test fun widgetPreviewIsRedactedWhenHidePreviewsEnabled() {
        assertEquals(
            SafePreview("ThoughtsDrafts Note", "Preview hidden for privacy"),
            ReminderPrivacy.widgetPreview(true, "Private title", "Private body")
        )
    }

    @Test fun previewsRemainAvailableWhenPrivacyPreferenceIsOff() {
        assertEquals("Actual title", ReminderPrivacy.notificationPreview(false, "Actual title", "first line\nsecond").title)
        assertEquals("first line", ReminderPrivacy.notificationPreview(false, "Actual title", "first line\nsecond").body)
        assertEquals("Actual title", ReminderPrivacy.widgetPreview(false, "Actual title", "first line").title)
    }
}
