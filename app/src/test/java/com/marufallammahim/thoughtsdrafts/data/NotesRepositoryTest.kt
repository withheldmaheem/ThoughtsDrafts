package com.marufallammahim.thoughtsdrafts.data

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
    @Test
    fun noteWritesRunOnInjectedIoDispatcher() = runTest {
        val io = StandardTestDispatcher(testScheduler)
        val dao = RecordingNotesDao()
        val repository = NotesRepository(dao, TestDispatchers(io))

        repository.saveNote(NoteEntity(id = "n1", title = "Title", body = "Body"))

        assertTrue(dao.lastWriteDispatcher === io)
        assertEquals("n1", dao.notes.single().id)
    }

    @Test
    fun taskWritesAndCompletionUpdatesRunOnInjectedIoDispatcher() = runTest {
        val io = StandardTestDispatcher(testScheduler)
        val dao = RecordingNotesDao()
        val repository = NotesRepository(dao, TestDispatchers(io))

        repository.saveTask(TaskEntity(id = "t1", title = "Task"))
        repository.setTaskCompleted("t1", true)

        assertTrue(dao.lastWriteDispatcher === io)
        assertTrue(dao.tasks.single().completed)
        assertTrue(dao.tasks.single().updatedAt > 0L)
    }

    @Test
    fun deleteRunsOnInjectedIoDispatcher() = runTest {
        val io = StandardTestDispatcher(testScheduler)
        val dao = RecordingNotesDao().apply {
            notes += NoteEntity(id = "n1", title = "Delete", body = "")
        }
        val repository = NotesRepository(dao, TestDispatchers(io))

        repository.deleteNote("n1")

        assertTrue(dao.lastWriteDispatcher === io)
        assertTrue(dao.notes.isEmpty())
    }

    @Test
    fun observedFlowsAreCollectedOnInjectedIoDispatcher() = runTest {
        val io = StandardTestDispatcher(testScheduler)
        val dao = RecordingNotesDao()
        val repository = NotesRepository(dao, TestDispatchers(io))

        val emitted = repository.observeNotes().toList()

        assertEquals(1, emitted.size)
        assertTrue(dao.lastFlowDispatcher === io)
    }

    @Test
    fun searchPassesOriginalQueryToDaoAndUsesIoDispatcher() = runTest {
        val io = StandardTestDispatcher(testScheduler)
        val dao = RecordingNotesDao()
        val repository = NotesRepository(dao, TestDispatchers(io))

        repository.searchNotes("বাংলা query").toList()

        assertEquals("বাংলা query", dao.lastSearchQuery)
        assertTrue(dao.lastFlowDispatcher === io)
    }

    private class TestDispatchers(override val io: CoroutineDispatcher) : DispatcherProvider

    private class RecordingNotesDao : NotesDao {
        val notes = mutableListOf<NoteEntity>()
        val tasks = mutableListOf<TaskEntity>()
        var lastWriteDispatcher: CoroutineDispatcher? = null
        var lastFlowDispatcher: CoroutineDispatcher? = null
        var lastSearchQuery: String? = null

        override fun observeNotes(): Flow<List<NoteEntity>> = flow {
            lastFlowDispatcher = coroutineContext[ContinuationInterceptor] as CoroutineDispatcher
            emit(notes.toList())
        }

        override suspend fun getNote(id: String): NoteEntity? = notes.firstOrNull { it.id == id }

        override fun searchNotes(query: String): Flow<List<NoteEntity>> = flow {
            lastSearchQuery = query
            lastFlowDispatcher = coroutineContext[ContinuationInterceptor] as CoroutineDispatcher
            emit(notes.filter { it.title.contains(query, ignoreCase = true) || it.body.contains(query, ignoreCase = true) })
        }

        override suspend fun upsertNote(note: NoteEntity) {
            lastWriteDispatcher = coroutineContext[ContinuationInterceptor] as CoroutineDispatcher
            notes.removeAll { it.id == note.id }
            notes += note
        }

        override suspend fun deleteNote(id: String) {
            lastWriteDispatcher = coroutineContext[ContinuationInterceptor] as CoroutineDispatcher
            notes.removeAll { it.id == id }
        }

        override fun observeTasks(): Flow<List<TaskEntity>> = flowOf(tasks.toList())

        override suspend fun upsertTask(task: TaskEntity) {
            lastWriteDispatcher = coroutineContext[ContinuationInterceptor] as CoroutineDispatcher
            tasks.removeAll { it.id == task.id }
            tasks += task
        }

        override suspend fun updateTaskCompletion(id: String, completed: Boolean, updatedAt: Long) {
            lastWriteDispatcher = coroutineContext[ContinuationInterceptor] as CoroutineDispatcher
            val index = tasks.indexOfFirst { it.id == id }
            if (index >= 0) tasks[index] = tasks[index].copy(completed = completed, updatedAt = updatedAt)
        }
    }
}
