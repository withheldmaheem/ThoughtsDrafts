package com.marufallammahim.thoughtsdrafts.data

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.CancellationException
import com.marufallammahim.thoughtsdrafts.diagnostics.AppDiagnostics
import kotlinx.coroutines.withContext
import androidx.room.RoomDatabase
import androidx.room.withTransaction

class NotesRepository(
    private val dao: NotesDao,
    private val dispatchers: DispatcherProvider = DefaultDispatcherProvider
) {
    fun observeNotes(): Flow<List<NoteEntity>> = dao.observeNotes().flowOn(dispatchers.io)
    fun observeArchivedNotes(): Flow<List<NoteEntity>> = dao.observeArchivedNotes().flowOn(dispatchers.io)
    fun observeNoteById(id: String): Flow<NoteEntity?> = dao.observeNoteById(id).flowOn(dispatchers.io)
    fun observeTasks(): Flow<List<TaskEntity>> = dao.observeTasks().flowOn(dispatchers.io)

    fun searchNotes(query: String, includeArchived: Boolean = false): Flow<List<NoteEntity>> {
        val matchQuery = FtsQuerySanitizer.toMatchQuery(query) ?: return searchNotesLike(query, includeArchived)
        return dao.searchNotes(matchQuery, query.trim().removePrefix("#"), includeArchived)
            .flowOn(dispatchers.io)
            .catch { error ->
                if (error is CancellationException) throw error
                AppDiagnostics.recordError("Search", "FTS query failed (length=${query.length}, archived=$includeArchived)", error)
                emitAll(searchNotesLike(query, includeArchived))
            }
    }

    fun searchNotesLike(query: String, includeArchived: Boolean = false): Flow<List<NoteEntity>> =
        if (query.isBlank()) flowOf(emptyList()) else {
            dao.searchNotesLike(query.trim().removePrefix("#"), includeArchived)
                .flowOn(dispatchers.io)
                .catch { error ->
                    if (error is CancellationException) throw error
                    AppDiagnostics.recordError("Search", "LIKE fallback failed (length=${query.length}, archived=$includeArchived)", error)
                    emit(emptyList())
                }
        }

    suspend fun saveNote(note: NoteEntity) = withContext(dispatchers.io) { dao.upsertNote(note) }
    suspend fun deleteNote(id: String) = withContext(dispatchers.io) { dao.deleteNote(id) }
    suspend fun updateNoteFlags(id: String, pinned: Boolean, archived: Boolean) =
        withContext(dispatchers.io) { dao.updateNoteFlags(id, pinned, archived, System.currentTimeMillis()) }
    suspend fun unarchiveNote(id: String) = withContext(dispatchers.io) {
        dao.getNote(id)?.let { dao.updateNoteFlags(id, it.pinned, false, System.currentTimeMillis()) }
    }

    suspend fun exportSnapshot(projects: List<ProjectEntity> = emptyList()) = withContext(dispatchers.io) {
        BackupSnapshot(dao.exportNotes(), dao.exportTasks(), projects)
    }

    suspend fun previewRestore(
        snapshot: BackupSnapshot,
        existingProjects: List<ProjectEntity> = emptyList(),
        existingTransactions: List<TransactionEntity> = emptyList()
    ): BackupRestorePreview = withContext(dispatchers.io) {
        val noteIds = dao.exportNotes().mapTo(hashSetOf()) { it.id }
        val taskIds = dao.exportTasks().mapTo(hashSetOf()) { it.id }
        val projectIds = existingProjects.mapTo(hashSetOf()) { it.id }
        val transactionIds = existingTransactions.mapTo(hashSetOf()) { it.id }
        BackupRestorePreview.calculate(
            snapshot = snapshot,
            existingNoteIds = noteIds,
            existingTaskIds = taskIds,
            existingProjectIds = projectIds,
            existingTransactionIds = transactionIds
        )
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
    private val dispatchers: DispatcherProvider = DefaultDispatcherProvider,
    private val database: RoomDatabase? = null,
    private val runInTransaction: suspend (suspend () -> Unit) -> Unit = { block -> block() }
) {
    fun observeProjects(): Flow<List<ProjectEntity>> = projects.observeProjects().flowOn(dispatchers.io)
    suspend fun exportProjects(): List<ProjectEntity> = withContext(dispatchers.io) { projects.exportProjects() }
    fun observeArchivedProjects(): Flow<List<ProjectEntity>> = projects.observeArchivedProjects().flowOn(dispatchers.io)
    fun observeActiveNoteCount(id: String): Flow<Int> = projects.observeActiveNoteCount(id).flowOn(dispatchers.io)
    suspend fun create(name: String): ProjectEntity = withContext(dispatchers.io) {
        require(name.isNotBlank()) { "Project name cannot be empty" }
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
    suspend fun unarchive(id: String) = withContext(dispatchers.io) {
        projects.unarchiveProject(id, System.currentTimeMillis())
    }
    suspend fun delete(id: String) = withContext(dispatchers.io) {
        val deleteProjectAndDetach: suspend () -> Unit = {
            projects.detachNotes(id, System.currentTimeMillis())
            projects.deleteProject(id)
        }
        if (database != null) {
            database.withTransaction { deleteProjectAndDetach() }
        } else {
            runInTransaction(deleteProjectAndDetach)
        }
    }
}


data class BackupRestorePreview(
    val incomingNotes: Int,
    val incomingTasks: Int,
    val noteConflicts: Int,
    val taskConflicts: Int,
    val incomingProjects: Int = 0,
    val incomingTransactions: Int = 0,
    val projectConflicts: Int = 0,
    val transactionConflicts: Int = 0
) {
    val newNotes: Int get() = (incomingNotes - noteConflicts).coerceAtLeast(0)
    val newTasks: Int get() = (incomingTasks - taskConflicts).coerceAtLeast(0)
    val newProjects: Int get() = (incomingProjects - projectConflicts).coerceAtLeast(0)
    val newTransactions: Int get() = (incomingTransactions - transactionConflicts).coerceAtLeast(0)

    companion object {
        fun calculate(
            snapshot: BackupSnapshot,
            existingNoteIds: Set<String>,
            existingTaskIds: Set<String>,
            existingProjectIds: Set<String>,
            existingTransactionIds: Set<String>
        ) = BackupRestorePreview(
            incomingNotes = snapshot.notes.size,
            incomingTasks = snapshot.tasks.size,
            noteConflicts = snapshot.notes.count { it.id in existingNoteIds },
            taskConflicts = snapshot.tasks.count { it.id in existingTaskIds },
            incomingProjects = snapshot.projects.size,
            incomingTransactions = snapshot.transactions.size,
            projectConflicts = snapshot.projects.count { it.id in existingProjectIds },
            transactionConflicts = snapshot.transactions.count { it.id in existingTransactionIds }
        )
    }
}
