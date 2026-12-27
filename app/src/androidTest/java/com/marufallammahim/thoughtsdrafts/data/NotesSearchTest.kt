package com.marufallammahim.thoughtsdrafts.data

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class NotesSearchTest {
    private lateinit var database: NotesDatabase

    @Before fun createDatabase() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        database = Room.inMemoryDatabaseBuilder(context, NotesDatabase::class.java)
            .allowMainThreadQueries()
            .build()
    }

    @After fun closeDatabase() {
        database.close()
    }

    @Test fun ftsSearchIncludesTagsAndCanIncludeArchivedNotes() = runBlocking {
        val now = System.currentTimeMillis()
        database.notesDao().upsertNotes(
            listOf(
                NoteEntity("active", "Ordinary title", "Body text", "Note", createdAt = now, updatedAt = now, tags = "garden, green"),
                NoteEntity("archived", "Old title", "Archived body", "Note", archived = true, createdAt = now, updatedAt = now, tags = "archive-tag")
            )
        )

        val tagMatches = database.notesDao().searchNotes("missingtoken", "garden", false).first()
        assertEquals(listOf("active"), tagMatches.map { it.id })

        val archivedMatches = database.notesDao().searchNotes("archived", "", true).first()
        assertEquals(listOf("archived"), archivedMatches.map { it.id })
    }
}
