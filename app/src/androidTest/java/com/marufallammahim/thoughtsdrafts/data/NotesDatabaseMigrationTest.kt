package com.marufallammahim.thoughtsdrafts.data

import android.database.sqlite.SQLiteDatabase
import androidx.room.Room
import androidx.room.testing.MigrationTestHelper
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class NotesDatabaseMigrationTest {
    @get:Rule
    val helper = MigrationTestHelper(
        InstrumentationRegistry.getInstrumentation(),
        NotesDatabase::class.java
    )

    @Test fun cleanV1DatabaseMigratesAndIndexesOnlySearchableNotes() = runBlocking {
        helper.createDatabase(TEST_DATABASE, 1).apply {
            execSQL("""
                INSERT INTO notes (
                    id, title, body, category, projectId, pinned, inVault,
                    archived, createdAt, updatedAt
                ) VALUES (
                    'note-1', 'বাংলা journal', 'compose search body', 'Note',
                    NULL, 0, 0, 0, 100, 100
                )
            """.trimIndent())
            execSQL("""
                INSERT INTO notes (
                    id, title, body, category, projectId, pinned, inVault,
                    archived, createdAt, updatedAt
                ) VALUES (
                    'archived-note', 'archived keyword', 'hidden from search', 'Note',
                    NULL, 0, 0, 1, 101, 101
                )
            """.trimIndent())
            close()
        }
        helper.runMigrationsAndValidate(
            TEST_DATABASE, 2, true, NotesDatabase.MIGRATION_1_2
        ).close()

        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val database = Room.databaseBuilder(
            context, NotesDatabase::class.java, TEST_DATABASE
        ).addMigrations(NotesDatabase.MIGRATION_1_2).build()
        try {
            assertEquals(
                listOf("note-1"),
                database.notesDao().searchNotes("\"বাংলা\"*").first().map { it.id }
            )
            assertTrue(database.notesDao().searchNotes("\"archived\"*").first().isEmpty())
            val fresh = NoteEntity(id = "note-2", title = "Fresh searchable", body = "trigger verification")
            database.notesDao().upsertNote(fresh)
            assertEquals(
                listOf("note-2"),
                database.notesDao().searchNotes("\"Fresh\"*").first().map { it.id }
            )
            database.notesDao().upsertNote(fresh.copy(title = "Updated searchable"))
            assertTrue(database.notesDao().searchNotes("\"Fresh\"*").first().isEmpty())
            assertEquals(listOf("note-2"), database.notesDao().searchNotes("\"Updated\"*").first().map { it.id })
            database.notesDao().deleteNote("note-2")
            assertTrue(database.notesDao().searchNotes("\"Updated\"*").first().isEmpty())
            database.vaultDao().upsertVaultNote(
                VaultNoteEntity(id = "vault-1", ciphertext = "ciphertext-only-payload")
            )
            assertTrue(database.notesDao().searchNotes("\"ciphertext\"*").first().isEmpty())
            assertEquals(
                "ciphertext-only-payload",
                database.vaultDao().getVaultNote("vault-1")?.ciphertext
            )
        } finally {
            database.close()
            context.deleteDatabase(TEST_DATABASE)
        }
    }

    @Test fun legacyVaultRowAbortsMigrationAndLeavesV1DataUntouched() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        helper.createDatabase(TEST_DATABASE, 1).apply {
            execSQL("""
                INSERT INTO notes (
                    id, title, body, category, projectId, pinned, inVault,
                    archived, createdAt, updatedAt
                ) VALUES (
                    'legacy-vault', 'possibly plaintext title', 'possibly plaintext body',
                    'Note', NULL, 0, 1, 0, 200, 200
                )
            """.trimIndent())
            close()
        }
        val database = Room.databaseBuilder(
            context, NotesDatabase::class.java, TEST_DATABASE
        ).addMigrations(NotesDatabase.MIGRATION_1_2).build()
        try {
            var failedClosed = false
            try {
                database.openHelper.writableDatabase
            } catch (_: IllegalStateException) {
                failedClosed = true
            }
            assertTrue("Migration must fail closed when legacy Vault rows exist", failedClosed)
        } finally {
            database.close()
        }

        val legacy = SQLiteDatabase.openDatabase(
            context.getDatabasePath(TEST_DATABASE).absolutePath,
            null,
            SQLiteDatabase.OPEN_READONLY
        )
        try {
            assertEquals(1, legacy.version)
            legacy.rawQuery(
                "SELECT title, body, inVault FROM notes WHERE id = 'legacy-vault'", null
            ).use { cursor ->
                assertTrue(cursor.moveToFirst())
                assertEquals("possibly plaintext title", cursor.getString(0))
                assertEquals("possibly plaintext body", cursor.getString(1))
                assertEquals(1, cursor.getInt(2))
            }
            legacy.rawQuery(
                "SELECT COUNT(*) FROM sqlite_master WHERE type='table' AND name='vault_notes'", null
            ).use { cursor ->
                assertTrue(cursor.moveToFirst())
                assertEquals(0, cursor.getInt(0))
            }
        } finally {
            legacy.close()
            context.deleteDatabase(TEST_DATABASE)
        }
    }

    private companion object {
        const val TEST_DATABASE = "thoughtsdrafts-migration-test.db"
    }
}
