package com.marufallammahim.thoughtsdrafts.ui

import androidx.compose.ui.graphics.Color
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class NoteColorPaletteTest {
    @Test fun malformedHexUsesFallback() {
        val fallback = Color(0xFF123456)
        assertEquals(fallback, parseColorOr("not-a-color", fallback))
        assertEquals(fallback, parseColorOr(null, fallback))
    }

    @Test fun everyManualTextAndBackgroundPairMeetsWcagAaContrast() {
        NoteColorPalette.backgrounds.forEach { background ->
            NoteColorPalette.textColors.forEach { text ->
                val resolved = NoteColorPalette.textHex(text.key, background.hex)
                assertTrue(
                    "${text.key} on ${background.key} resolved to $resolved",
                    NoteColorPalette.contrastRatio(resolved, background.hex) >= 4.5
                )
            }
        }
    }

    @Test fun automaticTextMeetsWcagAaForEveryPaperBackground() {
        NoteColorPalette.backgrounds.forEach { background ->
            val resolved = NoteColorPalette.textHex("AUTO", background.hex)
            assertTrue(
                "${background.key} resolved to $resolved",
                NoteColorPalette.contrastRatio(resolved, background.hex) >= 4.5
            )
        }
    }
}
