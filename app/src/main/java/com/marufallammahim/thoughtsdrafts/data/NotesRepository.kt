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
    suspend fun updateNoteFlags(id: String, pinned: Boolean, archived: Boolean) =
        withContext(dispatchers.io) { dao.updateNoteFlags(id, pinned, archived, System.currentTimeMillis()) }

    suspend fun exportSnapshot() = withContext(dispatchers.io) {
        BackupSnapshot(dao.exportNotes(), dao.exportTasks())
    }

    suspend fun restoreSnapshot(snapshot: BackupSnapshot) = withContext(dispatchers.io) {
        dao.restoreSnapshot(snapshot.notes, snapshot.tasks)
    }

    suspend fun saveTask(task: TaskEntity) = withContext(dispatchers.io) { dao.upsertTask(task) }
    suspend fun deleteTask(id: String) = withContext(dispatchers.io) { dao.deleteTask(id) }
    suspend fun setTaskCompleted(id: String, completed: Boolean) = withContext(dispatchers.io) {
        dao.updateTaskCompletion(id, completed, System.currentTimeMillis())
    }
}

class ProjectRepository(
    private val projects: ProjectDao,
    private val dispatchers: DispatcherProvider = DefaultDispatcherProvider
) {
    fun observeProjects(): Flow<List<ProjectEntity>> = projects.observeProjects().flowOn(dispatchers.io)
    suspend fun create(name: String): ProjectEntity = withContext(dispatchers.io) {
        val now = System.currentTimeMillis()
        ProjectEntity(java.util.UUID.randomUUID().toString(), name.trim(), createdAt = now, updatedAt = now)
            .also { projects.upsertProject(it) }
    }
    suspend fun rename(id: String, name: String) = withContext(dispatchers.io) {
        require(name.isNotBlank()) { "Project name cannot be empty" }
        projects.renameProject(id, name.trim(), System.currentTimeMillis())
    }
    suspend fun archive(id: String) = withContext(dispatchers.io) {
        projects.archiveProject(id, System.currentTimeMillis())
    }
    suspend fun delete(id: String) = withContext(dispatchers.io) {
        projects.detachNotes(id, System.currentTimeMillis())
        projects.deleteProject(id)
    }
}
