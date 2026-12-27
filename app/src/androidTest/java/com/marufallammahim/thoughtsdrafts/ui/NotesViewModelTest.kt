package com.marufallammahim.thoughtsdrafts.ui

import android.app.Application
import androidx.room.Room
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.marufallammahim.thoughtsdrafts.data.NoteEntity
import com.marufallammahim.thoughtsdrafts.data.NotesDatabase
import com.marufallammahim.thoughtsdrafts.data.TaskEntity
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class NotesViewModelTest {
    @Test fun viewModelPersistsAndExportsDatabaseContent() = runBlocking {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val database = Room.inMemoryDatabaseBuilder(context, NotesDatabase::class.java).build()
        val viewModel = NotesViewModel(context.applicationContext as Application, database)
        try {
            viewModel.saveNote(NoteEntity("vm-note", "ViewModel note", "Body")).join()
            viewModel.saveTask(TaskEntity("vm-task", "ViewModel task")).join()
            val snapshot = viewModel.exportSnapshot()
            assertEquals(listOf("vm-note"), snapshot.notes.map { it.id })
            assertEquals(listOf("vm-task"), snapshot.tasks.map { it.id })
        } finally { database.close() }
    }
}
