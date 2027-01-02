package com.marufallammahim.thoughtsdrafts.media

import android.appwidget.AppWidgetManager
import org.junit.Assert.assertEquals
import org.junit.Test

class WidgetRequestCodesTest {
    @Test fun quickCaptureCodesAreDeterministicAndDistinct() {
        val codes = listOf("NOTE", "VOICE", "EXPENSE").map { WidgetRequestCodes.quickCapture(42, it) }
        assertEquals(listOf(420, 421, 422), codes)
        assertEquals(true, codes.all { it >= 0 })
    }
    @Test fun stickyRefreshRejectsWidgetIdsNotOwnedByProvider() {
        assertEquals(true, WidgetRequestCodes.ownsWidget(7, intArrayOf(7, 8)))
        assertEquals(false, WidgetRequestCodes.ownsWidget(9, intArrayOf(7, 8)))
        assertEquals(false, WidgetRequestCodes.ownsWidget(AppWidgetManager.INVALID_APPWIDGET_ID, intArrayOf(AppWidgetManager.INVALID_APPWIDGET_ID, 7)))
    }
    @Test fun widgetThemePaletteFollowsSelectedTheme() {
        assertEquals(WidgetThemePalette.Light, WidgetThemePalette.forTheme("LIGHT"))
        assertEquals(WidgetThemePalette.Paper, WidgetThemePalette.forTheme("PAPER"))
        assertEquals(WidgetThemePalette.Amoled, WidgetThemePalette.forTheme("AMOLED"))
        assertEquals(WidgetThemePalette.Paper, WidgetThemePalette.forTheme("unknown"))
    }
    @Test fun stickyPreferenceKeyIsStablePerWidget() {
        assertEquals("note_7", WidgetRequestCodes.stickyPreferenceKey(7))
    }
}
