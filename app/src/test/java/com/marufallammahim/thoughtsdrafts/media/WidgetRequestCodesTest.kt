package com.marufallammahim.thoughtsdrafts.media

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
        assertEquals(false, WidgetRequestCodes.ownsWidget(-1, intArrayOf(-1, 7)))
    }
    @Test fun stickyPreferenceKeyIsStablePerWidget() {
        assertEquals("note_7", WidgetRequestCodes.stickyPreferenceKey(7))
    }
}
