package com.marufallammahim.thoughtsdrafts.ui

import org.junit.Assert.assertEquals
import org.junit.Test

class EditorAutosaveModeTest {
    @Test
    fun autosavingANewNoteKeepsEditorInEditMode() {
        assertEquals(
            ReaderMode.EDIT,
            readerModeAfterSave(ReaderMode.EDIT, explicitSave = false)
        )
    }

    @Test
    fun onlyExplicitSaveSwitchesEditorToViewMode() {
        assertEquals(
            ReaderMode.VIEW,
            readerModeAfterSave(ReaderMode.EDIT, explicitSave = true)
        )
    }

    @Test
    fun autosaveDoesNotSwitchAnExistingEditSessionToViewMode() {
        assertEquals(
            ReaderMode.EDIT,
            readerModeAfterSave(ReaderMode.EDIT, explicitSave = false)
        )
    }
}
