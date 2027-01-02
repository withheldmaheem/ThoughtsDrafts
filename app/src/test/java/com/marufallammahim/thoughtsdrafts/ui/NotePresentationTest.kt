package com.marufallammahim.thoughtsdrafts.ui

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class NotePresentationTest {
    @Test fun titleFallbackCleansFirstNonEmptyLine() {
        assertEquals("Chosen", NotePresentation.homeCardTitle(" Chosen ", "# Heading"))
        assertEquals("Heading", NotePresentation.homeCardTitle("", "### Heading\nSecond"))
        assertEquals("Task one", NotePresentation.homeCardTitle("", "### - [ ] Task one\nLater"))
        assertEquals("Untitled", NotePresentation.homeCardTitle("", " \n "))
    }
    @Test fun previewStripsDisplayOnlyMarkdown() {
        assertEquals("Task one bold text", NotePresentation.homePreview("### - [ ] Task one\n**bold** _text_"))
        assertEquals("Heading", NotePresentation.homePreview("## Heading"))
    }
    @Test fun highlightsOnlyTheFirstCaseInsensitiveMatch() {
        val annotated = NotePresentation.highlightMatch("Paper notes are paper", "PAPER")
        assertEquals("Paper notes are paper", annotated.text)
        assertEquals(1, annotated.spanStyles.size)
        assertEquals(0, annotated.spanStyles.first().start)
        assertEquals(5, annotated.spanStyles.first().end)
    }

    @Test fun renderedRichTextHidesEveryInlineFormattingMarker() {
        val source = "**bold** __under__ ==marked== ^^accent^^ ~italic~"
        assertEquals("bold under marked accent italic", NotePresentation.markdownAnnotatedLine(source).text)
        assertEquals("bold under marked accent italic", NotePresentation.cleanMarkdownLine(source))
    }

    @Test fun viewModeRendersAllInlineFormatsAndNestedCombinations() {
        val source = "**bold** ~italic~ __underlined__ ==highlight== ^^accent^^ `code` **~bold italic~** **__bold underline__** ==**bold highlight**=="
        val rendered = NotePresentation.markdownAnnotatedLine(source)
        assertEquals("bold italic underlined highlight accent code bold italic bold underline bold highlight", rendered.text)
        assertTrue(rendered.spanStyles.size >= 10)
        assertEquals(rendered.text, NotePresentation.cleanMarkdownLine(source))
    }
    @Test fun viewModeRendersAllHeadingLevelsAndBulletListsWithoutMarkdownMarkers() {
        assertEquals("Heading one", NotePresentation.markdownAnnotatedLine("# Heading one").text)
        assertEquals("Heading two", NotePresentation.markdownAnnotatedLine("## Heading two").text)
        assertEquals("Heading three", NotePresentation.markdownAnnotatedLine("### Heading three").text)
        assertEquals("•  First item", NotePresentation.markdownAnnotatedLine("- First item").text)
    }

    @Test fun checklistLabelsUseTheSameMarkdownRenderer() {
        val item = NotePresentation.checklist("- [ ] **bold** task").single()
        assertEquals("bold task", NotePresentation.markdownAnnotatedLine(item.text).text)
    }
    @Test fun emptyAndDanglingMarkersAreStrippedWithoutLosingText() {
        assertEquals("", NotePresentation.markdownAnnotatedLine("****").text)
        assertEquals("", NotePresentation.cleanMarkdownLine("****"))
        assertEquals("", NotePresentation.markdownAnnotatedLine("~~").text)
        assertEquals("~~~~E~F", NotePresentation.markdownAnnotatedLine("~~~~E~F").text)
        assertEquals("keep this text", NotePresentation.markdownAnnotatedLine("**keep this text").text)
        assertEquals("keep this text", NotePresentation.cleanMarkdownLine("keep this text__"))
    }
    @Test fun nestedChecklistTogglePreservesIndentationAndSiblingRows() {
        val body = "Parent\n  - [ ] Nested task\n  - [x] Done"
        assertEquals("Parent\n  - [x] Nested task\n  - [x] Done", NotePresentation.toggleChecklistLine(body, 1, true))
    }

    @Test fun checklistExtractionHandlesIndentedRows() {
        val items = NotePresentation.checklist("  - [ ] Nested\n- [x] Root")
        assertEquals(listOf("Nested", "Root"), items.map { it.text })
        assertEquals(listOf(false, true), items.map { it.checked })
    }

}
