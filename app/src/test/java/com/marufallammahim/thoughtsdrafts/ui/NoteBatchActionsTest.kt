package com.marufallammahim.thoughtsdrafts.ui

import com.marufallammahim.thoughtsdrafts.data.NoteEntity
import org.junit.Assert.assertEquals
import org.junit.Test

class NoteBatchActionsTest {
    private fun note(id: String, pinned: Boolean = false) = NoteEntity(
        id = id, title = id, body = "", category = "Note", pinned = pinned
    )

    @Test fun pinTogglesAllSelectedTogether() {
        assertEquals(listOf(true, true), NoteBatchActions.pin(listOf(note("a", true), note("b")), 10L).map { it.pinned })
        assertEquals(listOf(false, false), NoteBatchActions.pin(listOf(note("a", true), note("b", true)), 11L).map { it.pinned })
    }

    @Test fun pendingSingleAndBatchDeletesAreExcludedFromEveryList() {
        val notes = listOf(note("one"), note("two"), note("three"), note("four"))
        val visible = NoteBatchActions.excludePendingDeletes(notes, "one", setOf("three"))
        assertEquals(listOf("two", "four"), visible.map { it.id })
        assertEquals(true, NoteBatchActions.isPendingDelete("one", "one", emptySet()))
        assertEquals(true, NoteBatchActions.isPendingDelete("three", null, setOf("three")))
        assertEquals(false, NoteBatchActions.isPendingDelete("two", "one", setOf("three")))
    }

    @Test fun archiveColorAndProjectPreserveNoteContent() {
        val original = note("a")
        assertEquals(true, NoteBatchActions.archive(listOf(original), 12L).single().archived)
        assertEquals("MIDNIGHT_NAVY|AUTO", NoteBatchActions.color(listOf(original), "MIDNIGHT_NAVY|AUTO", 13L).single().paperColorKey)
        val moved = NoteBatchActions.moveToProject(listOf(original), "project-1", 14L).single()
        assertEquals("project-1", moved.projectId)
        assertEquals(original.body, moved.body)
    }
}
