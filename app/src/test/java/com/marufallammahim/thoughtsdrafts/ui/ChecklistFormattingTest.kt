package com.marufallammahim.thoughtsdrafts.ui

import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.input.TextFieldValue
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class ChecklistFormattingTest {
    @Test fun enterContinuesIndentedNestedChecklist() {
        val value = TextFieldValue("  - [ ] Parent\n", TextRange(15))
        val updated = ChecklistFormatting.continueChecklistOnEnter(value)
        assertEquals("  - [ ] Parent\n  - [ ] ", updated.text)
        assertEquals(23, updated.selection.start)
    }

    @Test fun enterEndsAnEmptyIndentedChecklistItem() {
        val value = TextFieldValue("  - [ ] Parent\n  - [ ] \n", TextRange(24))
        val updated = ChecklistFormatting.continueChecklistOnEnter(value)
        assertEquals("  - [ ] Parent\n\n", updated.text)
    }

    @Test fun backspaceAtChecklistContentStartConvertsToParagraph() {
        val value = TextFieldValue("Before\n  - [ ] Task", TextRange(15))
        val updated = ChecklistFormatting.backspaceAtChecklistStart(value)
        assertEquals("Before\nTask", updated?.text)
        assertEquals(7, updated?.selection?.start)
    }

    @Test fun softKeyboardBackspaceAtChecklistStartRemovesWholePrefix() {
        val previous = TextFieldValue("Before\n- [ ] Task", TextRange(13))
        val current = TextFieldValue("Before\n- [ ]Task", TextRange(12))
        val recovered = ChecklistFormatting.recoverBackspaceFromIme(previous, current)
        assertEquals("Before\nTask", recovered?.text)
        assertEquals(7, recovered?.selection?.start)
    }

    @Test fun checklistEnterDoesNotRewriteImeComposition() {
        val composing = TextFieldValue("  - [ ] Task\n", TextRange(13), TextRange(8, 12))
        assertEquals(composing, ChecklistFormatting.continueChecklistOnEnter(composing))
    }

    @Test fun collapsedInlineFormatRemainsActiveAndCanBeToggledOffAfterTyping() {
        listOf("**", "//", "_", "__", "==", "^^").forEach { marker ->
            val started = EditorFormatting.apply(TextFieldValue("", TextRange(0)), marker)
            assertEquals(marker + marker, started.text)
            val typedText = marker + "marked" + marker
            val typed = TextFieldValue(typedText, TextRange(marker.length + "marked".length))
            val toggledOff = EditorFormatting.apply(typed, marker)
            assertEquals("marked", toggledOff.text)
            assertEquals(6, toggledOff.selection.start)
        }
    }

    @Test fun backspaceAwayFromChecklistContentStartDoesNothing() {
        assertNull(ChecklistFormatting.backspaceAtChecklistStart(TextFieldValue("- [ ] Task", TextRange(9))))
    }
}
