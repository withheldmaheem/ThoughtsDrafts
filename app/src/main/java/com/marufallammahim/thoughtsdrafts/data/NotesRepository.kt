package com.marufallammahim.thoughtsdrafts.data

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.withContext

class NotesRepository(
    private val dao: NotesDao,
    private val dispatchers: DispatcherProvider = DefaultDispatcherProvider
) {
    fun observeNotes(): Flow<List<NoteEntity>> = dao.observeNotes().flowOn(dispatchers.io)
    fun observeTasks(): Flow<List<TaskEntity>> = dao.observeTasks().flowOn(dispatchers.io)

    fun searchNotes(query: String): Flow<List<NoteEntity>> {
        val matchQuery = FtsQuerySanitizer.toMatchQuery(query) ?: return flowOf(emptyList())
        return dao.searchNotes(matchQuery).flowOn(dispatchers.io)
    }

    suspend fun saveNote(note: NoteEntity) = withContext(dispatchers.io) { dao.upsertNote(note) }
    suspend fun deleteNote(id: String) = withContext(dispatchers.io) { dao.deleteNote(id) }
    suspend fun updateNoteFlags(id: String, pinned: Boolean, archived: Boolean) = withContext(dispatchers.io) { dao.updateNoteFlags(id, pinned, archived, System.currentTimeMillis()) }
    suspend fun exportSnapshot() = withContext(dispatchers.io) { BackupSnapshot(dao.exportNotes(), dao.exportTasks()) }
    suspend fun restoreSnapshot(snapshot: BackupSnapshot) = withContext(dispatchers.io) { dao.restoreSnapshot(snapshot.notes, snapshot.tasks) }
    suspend fun saveTask(task: TaskEntity) = withContext(dispatchers.io) { dao.upsertTask(task) }
    suspend fun setTaskCompleted(id: String, completed: Boolean) =
        withContext(dispatchers.io) {
            dao.updateTaskCompletion(id, completed, System.currentTimeMillis())
        }
}
