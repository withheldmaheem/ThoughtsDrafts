package com.marufallammahim.thoughtsdrafts.ui

import org.junit.Assert.assertEquals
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
        val source = "**bold** __under__ ==marked== ^^accent^^ //italic//"
        assertEquals("bold under marked accent italic", NotePresentation.markdownAnnotatedLine(source).text)
        assertEquals("bold under marked accent italic", NotePresentation.cleanMarkdownLine(source))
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
