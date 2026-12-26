package com.marufallammahim.thoughtsdrafts.data

import kotlinx.coroutines.flow.Flow

class NotesRepository(private val dao: NotesDao) {
    fun observeNotes(): Flow<List<NoteEntity>> = dao.observeNotes()
    fun observeTasks(): Flow<List<TaskEntity>> = dao.observeTasks()
    fun searchNotes(query: String): Flow<List<NoteEntity>> = dao.searchNotes(query)

    suspend fun saveNote(note: NoteEntity) = dao.upsertNote(note)
    suspend fun deleteNote(id: String) = dao.deleteNote(id)
    suspend fun saveTask(task: TaskEntity) = dao.upsertTask(task)
    suspend fun setTaskCompleted(id: String, completed: Boolean) =
        dao.updateTaskCompletion(id, completed, System.currentTimeMillis())
}
