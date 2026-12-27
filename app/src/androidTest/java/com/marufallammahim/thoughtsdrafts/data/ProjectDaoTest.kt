package com.marufallammahim.thoughtsdrafts.data

import androidx.room.Room
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class ProjectDaoTest {
    @Test fun projectDaoPersistsArchivesAndDetachesNoteRelations() = runBlocking {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val database = Room.inMemoryDatabaseBuilder(context, NotesDatabase::class.java).build()
        try {
            val dao = database.projectDao()
            dao.upsertProject(ProjectEntity("project-1", "Research"))
            database.notesDao().upsertNote(NoteEntity("note-1", "Linked", "Body", projectId = "project-1"))
            assertEquals(1, dao.activeNoteCount("project-1"))
            assertEquals("Research", dao.getProject("project-1")?.name)
            dao.detachNotes("project-1", 500L)
            assertNull(database.notesDao().getNote("note-1")?.projectId)
            assertEquals(0, dao.activeNoteCount("project-1"))
            dao.archiveProject("project-1", 600L)
            assertTrue(dao.observeProjects().first().isEmpty())
            assertTrue(dao.getProject("project-1")!!.archived)
        } finally {
            database.close()
        }
    }
}
