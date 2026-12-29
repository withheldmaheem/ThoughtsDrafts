package com.marufallammahim.thoughtsdrafts.ui

import org.junit.Assert.assertEquals
import org.junit.Test

class EditorFormattingTest {
    @Test fun boldToggleCanBeAppliedAndRemoved() {
        val bold = EditorFormatting.apply("hello", "**")
        assertEquals("**hello**", bold)
        assertEquals("hello", EditorFormatting.apply(bold, "**"))
    }

    @Test fun headingToggleCanBeAppliedAndRemoved() {
        val heading = EditorFormatting.apply("hello", "### ")
        assertEquals("### hello", heading)
        assertEquals("hello", EditorFormatting.apply(heading, "### "))
    }

    @Test fun checklistToggleCanBeAppliedAndRemoved() {
        val checklist = EditorFormatting.apply("task", "- [ ] ")
        assertEquals("- [ ] task", checklist)
        assertEquals("task", EditorFormatting.apply(checklist, "- [ ] "))
    }
}
