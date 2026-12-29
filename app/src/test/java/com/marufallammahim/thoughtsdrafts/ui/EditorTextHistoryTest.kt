package com.marufallammahim.thoughtsdrafts.ui

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.input.TextFieldValue
import org.junit.Test
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest

@OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)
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

    @Test fun inlineFormattingWrapsOnlySelectedText() {
        val result = EditorFormatting.apply(TextFieldValue("hello world", TextRange(6, 11)), "**")
        assertEquals("hello **world**", result.text)
        assertEquals(TextRange(8, 13), result.selection)
    }

    @Test fun inlineFormattingInsertsMarkersAtCursor() {
        val result = EditorFormatting.apply(TextFieldValue("hello", TextRange(2)), "_")
        assertEquals("he__llo", result.text)
        assertEquals(TextRange(3), result.selection)
    }

    @Test fun blockFormattingTouchesOnlySelectedLinesAndPreservesSelection() {
        val result = EditorFormatting.apply(TextFieldValue("first\nsecond\nthird", TextRange(6, 12)), "- [ ] ")
        assertEquals("first\n- [ ] second\nthird", result.text)
        assertEquals("second", result.text.substring(result.selection.min, result.selection.max))
    }

    @Test fun legacyFormattingOverloadFormatsWholeText() {
        assertEquals("**thought**", EditorFormatting.apply("thought", "**"))
        assertEquals("### one\n### two", EditorFormatting.apply("one\ntwo", "### "))
    }

    @Test fun inlineFormattingToggleRemovesExistingMarkers() {
        val wrapped = EditorFormatting.apply(TextFieldValue("**word**", TextRange(2, 6)), "**")
        assertEquals("word", wrapped.text)
        assertEquals(TextRange(0, 4), wrapped.selection)
        val selectedWithMarkers = EditorFormatting.apply(TextFieldValue("**word**", TextRange(0, 8)), "**")
        assertEquals("word", selectedWithMarkers.text)
    }

    @Test fun blockFormattingToggleRemovesExistingPrefixes() {
        assertEquals("one\ntwo", EditorFormatting.apply("### one\n### two", "### "))
        assertEquals("one\ntwo", EditorFormatting.apply("- one\n- two", "- "))
        assertEquals("one\ntwo", EditorFormatting.apply("    one\n    two", "CODE"))
    }

    @Test fun checklistFormattingToggleAddsAndRemovesPrefix() {
        val marked = EditorFormatting.apply(TextFieldValue("milk", TextRange(0, 4)), "- [ ] ")
        assertEquals("- [ ] milk", marked.text)
        val unmarked = EditorFormatting.apply(marked.copy(selection = TextRange(0, marked.text.length)), "- [ ] ")
        assertEquals("milk", unmarked.text)
    }

    @Test fun duplicateChecklistRowsToggleByIndexOnly() {
        val body = "- [ ] Buy milk\n- [ ] Buy milk"
        assertEquals("- [ ] Buy milk\n- [x] Buy milk", ChecklistFormatting.toggleLine(body, 1, true))
        assertEquals("- [x] Buy milk\n- [ ] Buy milk", ChecklistFormatting.toggleLine(body, 0, true))
    }

    @Test fun replacingUndoTimerCancelsPreviousSnackbarExpiry() = runTest {
        var active: Job? = null
        val expired = mutableListOf<String>()
        fun replace(label: String) {
            active?.cancel()
            active = launch {
                delay(5_000)
                expired += label
            }
        }
        replace("A")
        advanceTimeBy(4_000)
        replace("B")
        advanceTimeBy(1_000)
        runCurrent()
        assertTrue(expired.isEmpty())
        advanceTimeBy(4_000)
        runCurrent()
        assertEquals(listOf("B"), expired)
    }

    @Test fun formattingHelpersProduceMarkdownAndCodeBlocks() {
        assertEquals("**thought**", EditorFormatting.apply("thought", "**"))
        assertEquals("_thought_", EditorFormatting.apply("thought", "_"))
        assertEquals("### one\n### two", EditorFormatting.apply("one\ntwo", "### "))
        assertEquals("- [ ] one\n- [ ] two", EditorFormatting.apply("one\ntwo", "- [ ] "))
        assertEquals("    one\n    two", EditorFormatting.apply("one\ntwo", "CODE"))
    }
}
