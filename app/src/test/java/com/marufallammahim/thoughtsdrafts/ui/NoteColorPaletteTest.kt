package com.marufallammahim.thoughtsdrafts.ui

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class NoteColorPaletteTest {
    @Test fun legacyKeysRemainReadable() {
        assertEquals(NoteColorSelection("DEFAULT", "AUTO"), NoteColorPalette.decode("DEFAULT"))
        assertEquals(NoteColorSelection("WARM_IVORY", "AUTO"), NoteColorPalette.decode("IVORY"))
        assertEquals(NoteColorSelection("HONEY_MUSTARD", "AUTO"), NoteColorPalette.decode("MUSTARD"))
        assertEquals(NoteColorSelection("TERRACOTTA_CORAL", "AUTO"), NoteColorPalette.decode("CORAL"))
        assertEquals(NoteColorSelection("TEAL_BREEZE", "AUTO"), NoteColorPalette.decode("TEAL"))
    }
    @Test fun allTwentyBackgroundsAndEightTextKeysRoundTrip() {
        assertEquals(20, NoteColorPalette.backgrounds.size)
        assertEquals(8, NoteColorPalette.textColors.size)
        NoteColorPalette.backgrounds.forEach { bg -> NoteColorPalette.textColors.forEach { text ->
            assertEquals(NoteColorSelection(bg.key, text.key), NoteColorPalette.decode(NoteColorPalette.encode(bg.key, text.key)))
        } }
    }
    @Test fun autoTextMeetsWcagContrastForEveryBackground() {
        NoteColorPalette.backgrounds.forEach { bg ->
            val text = NoteColorPalette.textHex("AUTO", bg.hex)
            assertTrue(NoteColorPalette.contrastRatio(text, bg.hex) >= 4.5)
        }
    }
}
