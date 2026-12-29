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
}
