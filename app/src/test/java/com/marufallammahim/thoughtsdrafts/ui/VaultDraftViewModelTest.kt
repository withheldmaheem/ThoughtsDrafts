package com.marufallammahim.thoughtsdrafts.ui

import androidx.compose.ui.text.input.TextFieldValue
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class VaultDraftViewModelTest {
    @Test fun clearRemovesAllPrivateText() {
        val draft = VaultDraftViewModel().apply {
            editingId = "id"; title = "secret"; tags = "t"; bodyValue = TextFieldValue("body")
            originalBodyDocument = "doc"; search = "s"; bodyChanged = true
        }
        draft.clear()
        assertNull(draft.editingId)
        assertEquals("", draft.title + draft.tags + draft.bodyValue.text + draft.originalBodyDocument + draft.search)
        assertEquals(false, draft.bodyChanged)
    }
}
