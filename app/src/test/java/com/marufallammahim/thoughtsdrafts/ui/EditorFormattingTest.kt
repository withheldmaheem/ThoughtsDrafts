package com.marufallammahim.thoughtsdrafts.ui

import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.input.TextFieldValue
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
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

    @Test fun activeFormatsDetectCursorInsideBoldAndEmptyPendingBold() {
        assertTrue("Bold" in EditorFormatting.activeFormats(TextFieldValue("**bold**", TextRange(4))))
        assertTrue("Bold" in EditorFormatting.activeFormats(TextFieldValue("****", TextRange(2))))
    }
    @Test fun activeFormatsDetectSelectionAndNestedFormatting() {
        assertTrue("Bold" in EditorFormatting.activeFormats(TextFieldValue("**bold text**", TextRange(2, 6))))
        val nested = EditorFormatting.activeFormats(TextFieldValue("**~text~**", TextRange(4)))
        assertTrue("Bold" in nested)
        assertTrue("Italic" in nested)
    }
    @Test fun activeFormatsDetectHeadingAndBulletAtLineStart() {
        assertTrue("Heading" in EditorFormatting.activeFormats(TextFieldValue("### Heading", TextRange(5))))
        assertTrue("Bullet" in EditorFormatting.activeFormats(TextFieldValue("- item", TextRange(2))))
    }
    @Test fun emptyCursorFormatCanBeToggledOffWithoutDanglingMarkers() {
        val pending = EditorFormatting.apply(TextFieldValue("", TextRange(0)), "**")
        assertEquals("****", pending.text)
        assertEquals("", EditorFormatting.apply(pending, "**").text)
    }
    @Test fun partialSelectionInsideActiveFormatUnwrapsInsteadOfDoubleWrapping() {
        val value = TextFieldValue("**bold text**", TextRange(2, 6))
        val toggled = EditorFormatting.apply(value, "**")
        assertEquals("bold text", toggled.text)
        assertEquals(TextRange(0, 4), toggled.selection)
    }
    @Test fun checklistToggleCanBeAppliedAndRemoved() {
        val checklist = EditorFormatting.apply("task", "- [ ] ")
        assertEquals("- [ ] task", checklist)
        assertEquals("task", EditorFormatting.apply(checklist, "- [ ] "))
    }
    @Test fun togglingBetweenTwoBoldRunsDoesNotRemoveTheirMarkers() {
        val value = TextFieldValue("**a** b **c**", TextRange(6))
        val toggled = EditorFormatting.apply(value, "**")
        assertEquals("**a** ****b **c**", toggled.text)
    }

}
