package com.marufallammahim.thoughtsdrafts.data

import kotlinx.coroutines.CancellationException
import androidx.compose.ui.text.AnnotatedString
import com.marufallammahim.thoughtsdrafts.ui.RichNoteVisualTransformation
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.coroutines.ContinuationInterceptor
import kotlin.coroutines.coroutineContext

@OptIn(ExperimentalCoroutinesApi::class)
class NotesRepositoryTest {
    @Test fun noteWritesRunOnInjectedIoDispatcher() = runTest {
        val io = StandardTestDispatcher(testScheduler)
        val dao = RecordingNotesDao()
        val repository = NotesRepository(dao, TestDispatchers(io))
        repository.saveNote(NoteEntity(id = "n1", title = "Title", body = "Body"))
        assertTrue(dao.lastWriteDispatcher === io)
        assertEquals("n1", dao.notes.single().id)
    }

    @Test fun taskWritesAndCompletionUpdatesRunOnInjectedIoDispatcher() = runTest {
        val io = StandardTestDispatcher(testScheduler)
        val dao = RecordingNotesDao()
        val repository = NotesRepository(dao, TestDispatchers(io))
        repository.saveTask(TaskEntity(id = "t1", title = "Task"))
        repository.setTaskCompleted("t1", true)
        assertTrue(dao.lastWriteDispatcher === io)
        assertTrue(dao.tasks.single().completed)
        assertTrue(dao.tasks.single().updatedAt > 0L)
    }

    @Test fun deleteRunsOnInjectedIoDispatcher() = runTest {
        val io = StandardTestDispatcher(testScheduler)
        val dao = RecordingNotesDao().apply {
            notes += NoteEntity(id = "n1", title = "Delete", body = "")
        }
        val repository = NotesRepository(dao, TestDispatchers(io))
        repository.deleteNote("n1")
        assertTrue(dao.lastWriteDispatcher === io)
        assertTrue(dao.notes.isEmpty())
    }

    @Test fun observedFlowsAreCollectedOnInjectedIoDispatcher() = runTest {
        val io = StandardTestDispatcher(testScheduler)
        val dao = RecordingNotesDao()
        val repository = NotesRepository(dao, TestDispatchers(io))
        val emitted = repository.observeNotes().toList()
        assertEquals(1, emitted.size)
        assertTrue(dao.lastFlowDispatcher === io)
    }

    @Test fun searchPassesSanitizedFtsExpressionToDaoAndUsesIoDispatcher() = runTest {
        val io = StandardTestDispatcher(testScheduler)
        val dao = RecordingNotesDao()
        val repository = NotesRepository(dao, TestDispatchers(io))
        repository.searchNotes("বাংলা query").toList()
        assertEquals("\"বাংলা\" AND \"query\"*", dao.lastSearchQuery)
        assertTrue(dao.lastFlowDispatcher === io)
    }

    @Test fun ftsFailureFallsBackToLikeAndKeepsArchivedScope() = runTest {
        val dao = RecordingNotesDao().apply {
            notes += NoteEntity("active", "Needle", "body")
            notes += NoteEntity("archived", "Needle archived", "body", archived = true)
            ftsFailure = IllegalStateException("FTS unavailable")
        }
        val results = NotesRepository(dao).searchNotes("needle", includeArchived = true).toList().single()
        assertEquals(listOf("active", "archived"), results.map { it.id })
        assertEquals(1, dao.likeSearchCalls)
    }

    @Test fun ftsCancellationPropagatesWithoutLikeFallback() = runTest {
        val cancellation = CancellationException("cancel search")
        val dao = RecordingNotesDao().apply { ftsFailure = cancellation }
        try {
            NotesRepository(dao).searchNotes("needle").toList()
            throw AssertionError("Expected cancellation to propagate")
        } catch (actual: CancellationException) {
            assertEquals(cancellation.message, actual.message)
        }
        assertEquals(0, dao.likeSearchCalls)
    }

    @Test fun tagSearchPassesTagTermToSqlFallback() = runTest {
        val dao = RecordingNotesDao().apply { notes += NoteEntity("tagged", "Other", "", "Note", tags = "garden, green") }
        val results = NotesRepository(dao).searchNotes("garden").toList().single()
        assertEquals(listOf("tagged"), results.map { it.id })
        assertEquals("garden", dao.lastTagQuery)
    }

    @Test fun punctuationOnlySearchUsesLikeFallbackAndReturnsEmpty() = runTest {
        val dao = RecordingNotesDao()
        val emitted = NotesRepository(dao).searchNotes("... 🔥 --").toList()
        assertTrue(emitted.single().isEmpty())
        assertEquals(null, dao.lastSearchQuery)
        assertEquals(1, dao.likeSearchCalls)
    }

    @Test fun restorePreviewCountsIncomingNewAndConflictingStableIds() = runTest {
        val dao = RecordingNotesDao().apply {
            notes += NoteEntity("existing-note", "Existing", "Body")
            tasks += TaskEntity("existing-task", "Existing task")
        }
        val incoming = BackupSnapshot(
            notes = listOf(NoteEntity("existing-note", "Replacement", "New"), NoteEntity("new-note", "New", "Body")),
            tasks = listOf(TaskEntity("existing-task", "Replacement"), TaskEntity("new-task", "New task"))
        )
        val preview = NotesRepository(dao).previewRestore(incoming)
        assertEquals(2, preview.incomingNotes)
        assertEquals(2, preview.incomingTasks)
        assertEquals(1, preview.noteConflicts)
        assertEquals(1, preview.taskConflicts)
        assertEquals(1, preview.newNotes)
        assertEquals(1, preview.newTasks)
    }


    @Test fun archivedNotesCanBeObservedAndUnarchivedWithoutLosingPin() = runTest {
        val dao = RecordingNotesDao().apply { notes += NoteEntity("archived", "Old", "", pinned = true, archived = true) }
        val repository = NotesRepository(dao)
        assertEquals(listOf("archived"), repository.observeArchivedNotes().toList().single().map { it.id })
        repository.unarchiveNote("archived")
        assertTrue(repository.observeArchivedNotes().toList().single().isEmpty())
        assertTrue(dao.notes.single().pinned)
        assertTrue(!dao.notes.single().archived)
    }

    private class TestDispatchers(override val io: CoroutineDispatcher) : DispatcherProvider

    private class RecordingNotesDao : NotesDao {
        val notes = mutableListOf<NoteEntity>()
        val tasks = mutableListOf<TaskEntity>()
        var lastWriteDispatcher: CoroutineDispatcher? = null
        var lastFlowDispatcher: CoroutineDispatcher? = null
        var lastSearchQuery: String? = null
        var lastTagQuery: String? = null
        var ftsFailure: Throwable? = null
        var likeSearchCalls: Int = 0

        override fun observeArchivedNotes(): Flow<List<NoteEntity>> = flowOf(notes.filter { it.archived })
        override fun observeNotes(): Flow<List<NoteEntity>> = flow {
            lastFlowDispatcher = coroutineContext[ContinuationInterceptor] as CoroutineDispatcher
            emit(notes.toList())
        }
        override suspend fun getNote(id: String): NoteEntity? = notes.firstOrNull { it.id == id }
        override suspend fun getFutureReminders(now: Long): List<NoteEntity> = notes.filter { !it.archived && it.reminderAt != null && it.reminderAt > now }
        override fun observeNoteById(id: String): Flow<NoteEntity?> = flowOf(notes.firstOrNull { it.id == id })
        override fun searchNotesLike(query: String, includeArchived: Boolean): Flow<List<NoteEntity>> = flow {
            likeSearchCalls++
            emit(notes.filter { (includeArchived || !it.archived) && (it.title.contains(query, ignoreCase = true) || it.body.contains(query, ignoreCase = true) || it.tags.contains(query, ignoreCase = true)) })
        }
        override fun searchNotes(matchQuery: String, tagQuery: String, includeArchived: Boolean): Flow<List<NoteEntity>> = flow {
            ftsFailure?.let { throw it }
            lastSearchQuery = matchQuery
            lastTagQuery = tagQuery
            lastFlowDispatcher = coroutineContext[ContinuationInterceptor] as CoroutineDispatcher
            emit(notes.filter { (includeArchived || !it.archived) && (it.title.contains(tagQuery, true) || it.body.contains(tagQuery, true) || it.tags.contains(tagQuery, true)) })
        }
        override suspend fun upsertNote(note: NoteEntity) {
            lastWriteDispatcher = coroutineContext[ContinuationInterceptor] as CoroutineDispatcher
            notes.removeAll { it.id == note.id }
            notes += note
        }
        override suspend fun upsertNotes(notes: List<NoteEntity>) { notes.forEach { upsertNote(it) } }
        override suspend fun exportNotes(): List<NoteEntity> = notes.toList()
        override suspend fun updateNoteFlags(id: String, pinned: Boolean, archived: Boolean, updatedAt: Long) {
            val index = notes.indexOfFirst { it.id == id }
            if (index >= 0) notes[index] = notes[index].copy(pinned = pinned, archived = archived, updatedAt = updatedAt)
        }
        override suspend fun deleteNote(id: String) {
            lastWriteDispatcher = coroutineContext[ContinuationInterceptor] as CoroutineDispatcher
            notes.removeAll { it.id == id }
        }
        override fun observeTasks(): Flow<List<TaskEntity>> = flowOf(tasks.toList())
        override suspend fun getTask(id: String): TaskEntity? = tasks.firstOrNull { it.id == id }
        override suspend fun deleteTask(id: String) {
            lastWriteDispatcher = coroutineContext[ContinuationInterceptor] as CoroutineDispatcher
            tasks.removeAll { it.id == id }
        }
        override suspend fun upsertTask(task: TaskEntity) {
            lastWriteDispatcher = coroutineContext[ContinuationInterceptor] as CoroutineDispatcher
            tasks.removeAll { it.id == task.id }
            tasks += task
        }
        override suspend fun upsertTasks(tasks: List<TaskEntity>) { tasks.forEach { upsertTask(it) } }
        override suspend fun exportTasks(): List<TaskEntity> = tasks.toList()
        override suspend fun updateTaskCompletion(id: String, completed: Boolean, updatedAt: Long) {
            lastWriteDispatcher = coroutineContext[ContinuationInterceptor] as CoroutineDispatcher
            val index = tasks.indexOfFirst { it.id == id }
            if (index >= 0) tasks[index] = tasks[index].copy(completed = completed, updatedAt = updatedAt)
        }
    }
}
