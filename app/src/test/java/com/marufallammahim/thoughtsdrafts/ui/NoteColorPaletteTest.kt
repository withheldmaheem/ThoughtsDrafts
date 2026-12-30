package com.marufallammahim.thoughtsdrafts.ui

import androidx.compose.ui.graphics.Color
import org.junit.Assert.assertEquals
import org.junit.Test

class NoteColorPaletteTest {
    @Test fun malformedHexUsesFallback() {
        val fallback = Color(0xFF123456)
        assertEquals(fallback, parseColorOr("not-a-color", fallback))
        assertEquals(fallback, parseColorOr(null, fallback))
    }
}
