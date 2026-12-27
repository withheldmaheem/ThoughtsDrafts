package com.marufallammahim.thoughtsdrafts.ui

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.input.TextFieldValue
import org.junit.Test

class EditorTextHistoryTest {
    @Test fun undoAndRedoRestorePreviousText() {
        val history = EditorTextHistory("first").push("second").push("third")
        assertEquals("second", history.undo().current)
        assertEquals("third", history.undo().redo().current)
    }
    @Test fun editingAfterUndoDropsRedoBranch() {
        val history = EditorTextHistory("one").push("two").push("three").undo().push("replacement")
        assertEquals(listOf("one", "two", "replacement"), history.entries)
        assertFalse(history.canRedo)
    }
    @Test fun historyIsBoundedAndIgnoresNoOp() {
        val initial = EditorTextHistory("same").push("same")
        assertEquals(1, initial.entries.size)
        val bounded = (1..100).fold(initial) { state, value -> state.push(value.toString()) }
        assertEquals(80, bounded.entries.size)
        assertTrue(bounded.canUndo)
    }
    @Test fun formattingHelpersProduceMarkdownAndCodeBlocks() {
        assertEquals("**thought**", EditorFormatting.apply("thought", "**"))
        assertEquals("_thought_", EditorFormatting.apply("thought", "_"))
        assertEquals("### one\n### two", EditorFormatting.apply("one\ntwo", "### "))
        assertEquals("- [ ] one\n- [ ] two", EditorFormatting.apply("one\ntwo", "- [ ] "))
        assertEquals("    one\n    two", EditorFormatting.apply("one\ntwo", "CODE"))
    }
}
