package com.marufallammahim.thoughtsdrafts.ui

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.input.TextFieldValue

class ChecklistPresentationTest {
    @Test fun parsesTogglesAndPreservesSurroundingText() {
        val source = "Intro\n- [ ] one\n- [x] two\n## End"
        assertEquals(2, NotePresentation.checklist(source).size)
        val toggled = NotePresentation.toggleChecklistLine(source, 1, true)
        assertTrue(toggled.contains("- [x] one"))
        assertTrue(toggled.contains("- [x] two"))
        assertTrue(toggled.endsWith("## End"))
        assertEquals(source, NotePresentation.toggleChecklistLine(source, 0, true))
    }
    @Test fun groupsAndDetectsAllDone() {
        val source = "- [x] done\n- [ ] todo"
        assertEquals(1, NotePresentation.checkedItems(source).size)
        assertEquals(1, NotePresentation.uncheckedItems(source).size)
        assertFalse(NotePresentation.allChecklistItemsChecked(source))
        assertTrue(NotePresentation.allChecklistItemsChecked("- [x] done"))
    }
    @Test fun deleteCheckedLeavesProseAndOpenItems() {
        assertEquals("Intro\n- [ ] todo\nEnd", NotePresentation.deleteCheckedItems("Intro\n- [x] done\n- [ ] todo\nEnd"))
    }
    @Test fun enterContinuesChecklistAndEmptyItemExits() {
        val continued = ChecklistFormatting.continueChecklistOnEnter(TextFieldValue("- [ ] one\n", TextRange(10)))
        assertEquals("- [ ] one\n- [ ] ", continued.text)
        assertEquals(16, continued.selection.end)
        val exited = ChecklistFormatting.continueChecklistOnEnter(TextFieldValue("- [ ] \n", TextRange(7)))
        assertEquals("\n", exited.text)
    }

}
