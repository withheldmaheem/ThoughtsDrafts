package com.marufallammahim.thoughtsdrafts.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class RichNoteDocumentTest {
    @Test fun importsLegacyMarkdownAndKeepsVisibleTextClean() {
        val doc = RichNoteDocument.fromStored("# Heading\n  - [ ] Task\n**bold** _italic_")
        assertEquals("Heading\nTask\nbold italic", doc.plainText())
        assertEquals(RichBlockType.HEADING_1, doc.blocks[0].type)
        assertEquals(RichBlockType.CHECKLIST, doc.blocks[1].type)
        assertTrue(doc.blocks[2].spans.any { InlineStyle.BOLD in it.styles })
        assertTrue(doc.blocks[2].spans.any { InlineStyle.ITALIC in it.styles })
    }

    @Test fun encodeDecodePreservesCombinedStyles() {
        val doc = RichNoteDocument(
            listOf(
                RichBlock(
                    type = RichBlockType.HEADING_2,
                    text = "Title",
                    spans = listOf(RichSpan(0, 5, setOf(InlineStyle.BOLD, InlineStyle.UNDERLINE)))
                )
            )
        )
        val encoded = doc.encode()
        assertTrue(encoded.startsWith(RichNoteDocument.PREFIX))
        assertEquals(doc, RichNoteDocument.fromStored(encoded))
    }

    @Test fun checklistEnterAndBackspaceAtZeroAreSafe() {
        val doc = RichNoteDocument(listOf(RichBlock(RichBlockType.CHECKLIST, "Task")))
        assertEquals(2, doc.continueChecklist(0).blocks.size)
        assertEquals(RichBlockType.PARAGRAPH, doc.backspaceAtStart(0, 0).blocks[0].type)
        assertEquals("Task", RichNoteDocument.toPlainText(doc.encode()))
    }

    @Test fun editsClampRangesAndShiftStyles() {
        assertEquals(0..-1, RichNoteDocument.clampRange(0, -9, 99))
        val doc = RichNoteDocument(listOf(RichBlock(text = "abcd", spans = listOf(RichSpan(2, 4, setOf(InlineStyle.BOLD))))))
        val changed = doc.editText(0, 0, 0, "XY")
        assertEquals(4, changed.blocks[0].spans.single().start)
        val styled = changed.editText(0, 6, 6, "z", setOf(InlineStyle.ITALIC, InlineStyle.UNDERLINE))
        assertTrue(styled.blocks[0].spans.any { it.styles.containsAll(setOf(InlineStyle.ITALIC, InlineStyle.UNDERLINE)) })
    }
}
