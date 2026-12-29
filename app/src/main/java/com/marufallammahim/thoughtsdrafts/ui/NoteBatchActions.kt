package com.marufallammahim.thoughtsdrafts.ui

import com.marufallammahim.thoughtsdrafts.data.NoteEntity

/** Pure batch transformations shared by the multi-select UI and unit tests. */
object NoteBatchActions {
    fun pin(notes: List<NoteEntity>, now: Long = System.currentTimeMillis()): List<NoteEntity> {
        val nextPinned = !notes.all { it.pinned }
        return notes.map { it.copy(pinned = nextPinned, updatedAt = now) }
    }
    fun archive(notes: List<NoteEntity>, now: Long = System.currentTimeMillis()): List<NoteEntity> =
        notes.map { it.copy(archived = true, updatedAt = now) }
    fun color(notes: List<NoteEntity>, paperColorKey: String, now: Long = System.currentTimeMillis()): List<NoteEntity> =
        notes.map { it.copy(paperColorKey = paperColorKey, updatedAt = now) }
    fun moveToProject(notes: List<NoteEntity>, projectId: String?, now: Long = System.currentTimeMillis()): List<NoteEntity> =
        notes.map { it.copy(projectId = projectId, updatedAt = now) }

    fun isPendingDelete(noteId: String, pendingDeleteId: String?, pendingBatchDeleteIds: Set<String>): Boolean =
        noteId == pendingDeleteId || noteId in pendingBatchDeleteIds

    fun excludePendingDeletes(
        notes: List<NoteEntity>,
        pendingDeleteId: String?,
        pendingBatchDeleteIds: Set<String>
    ): List<NoteEntity> = notes.filterNot { isPendingDelete(it.id, pendingDeleteId, pendingBatchDeleteIds) }
}
