package com.marufallammahim.thoughtsdrafts.data

import androidx.compose.ui.text.AnnotatedString
import com.marufallammahim.thoughtsdrafts.ui.RichNoteVisualTransformation
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class RichNoteDocumentTest {
    @Test fun singleTildeItalicKeepsEveryAsciiCharacter() {
        val transformed = RichNoteVisualTransformation.filter(AnnotatedString("~abc~")).text.text
        assertEquals("abc", transformed.filterNot { it == '\u200B' })
    }

    @Test fun singleTildeItalicKeepsEveryBengaliCharacter() {
        val transformed = RichNoteVisualTransformation.filter(AnnotatedString("~বাংলা~")).text.text
        assertEquals("বাংলা", transformed.filterNot { it == '\u200B' })
    }

    @Test fun visualTransformationPreservesTextAcrossBlockAndInlineMarkers() {
        val source = "# Heading\n- [ ] Task\n- Bullet\n**bold _italic_** __under__ ==marked== ^^accent^^ ~বাংলা~"
        val transformed = RichNoteVisualTransformation.filter(AnnotatedString(source)).text.text
        assertEquals("Heading\n☐ Task\n• Bullet\nbold italic under marked accent বাংলা", transformed.filterNot { it == '\u200B' })
    }

    @Test fun emptyInlineDelimitersAndLoneTildeDoNotThrowOrEatAdjacentText() {
        val source = "****A____B====C^^^^D~~~~E~F"
        val transformed = RichNoteVisualTransformation.filter(AnnotatedString(source)).text.text
        assertEquals("ABCD~~~~E~F", transformed.filterNot { it == '\u200B' })
    }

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

    @Test fun bengaliAndSupplementaryCharactersRoundTripWithoutOffsetLoss() {
        val original = RichNoteDocument(
            listOf(
                RichBlock(
                    RichBlockType.HEADING_1,
                    "বাংলা 👩🏽‍💻",
                    spans = listOf(RichSpan(0, "বাংলা".length, setOf(InlineStyle.BOLD)))
                ),
                RichBlock(RichBlockType.CHECKLIST, "পরীক্ষা", checked = true)
            )
        )
        val encoded = original.encode()
        assertEquals(original, RichNoteDocument.fromStored(encoded))
        assertEquals("বাংলা 👩🏽‍💻\nপরীক্ষা", RichNoteDocument.toPlainText(encoded))
    }

    @Test fun importsIndentedNestedChecklistsAndStripsAllMarkers() {
        val document = RichNoteDocument.fromMarkdown("  - [ ] মূল কাজ\n    - [x] উপকাজ")
        assertEquals(2, document.blocks.size)
        assertTrue(document.blocks.all { it.type == RichBlockType.CHECKLIST })
        assertEquals("মূল কাজ\nউপকাজ", document.plainText())
        assertEquals("মূল কাজ\nউপকাজ", RichNoteDocument.toPlainText("  - [ ] মূল কাজ\n    - [x] উপকাজ"))
    }

    @Test fun importsUnderlineHighlightAndAccentWithoutLeakingMarkers() {
        val document = RichNoteDocument.fromMarkdown("**bold** __under__ ==marked== ^^accent^^ ~italic~")
        assertEquals("bold under marked accent italic", document.plainText())
        assertTrue(document.blocks.single().spans.any { InlineStyle.BOLD in it.styles })
        assertTrue(document.blocks.single().spans.any { InlineStyle.UNDERLINE in it.styles })
        assertTrue(document.blocks.single().spans.any { InlineStyle.HIGHLIGHT in it.styles })
        assertTrue(document.blocks.single().spans.any { InlineStyle.ACCENT in it.styles })
        assertTrue(document.blocks.single().spans.any { InlineStyle.ITALIC in it.styles })
        val encoded = document.encode()
        assertEquals(document, RichNoteDocument.fromStored(encoded))
        assertEquals(document.plainText(), RichNoteDocument.toPlainText(encoded))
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
    @Test fun richDocumentMarkdownRoundTripPreservesBlocksAndCombinedInlineStyles() {
        val original = RichNoteDocument(
            listOf(
                RichBlock(RichBlockType.HEADING_2, "শিরোনাম"),
                RichBlock(
                    RichBlockType.CHECKLIST,
                    "বাংলা 👩🏽‍💻",
                    checked = true,
                    spans = listOf(
                        RichSpan(0, 5, setOf(InlineStyle.BOLD, InlineStyle.UNDERLINE)),
                        RichSpan(6, "বাংলা 👩🏽‍💻".length, setOf(InlineStyle.ITALIC, InlineStyle.HIGHLIGHT))
                    )
                ),
                RichBlock(text = "একটি তালিকা", bullet = true)
            )
        )
        assertEquals(original, RichNoteDocument.fromMarkdown(original.toMarkdown()))
    }

}
