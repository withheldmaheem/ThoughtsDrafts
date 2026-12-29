package com.marufallammahim.thoughtsdrafts.data

import androidx.room.testing.MigrationTestHelper
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class NotesDatabaseV4MigrationTest {
    @get:Rule
    val helper = MigrationTestHelper(
        InstrumentationRegistry.getInstrumentation(),
        NotesDatabase::class.java
    )

    @Test fun versionThreePreservesRowsAndAddsReminderPaperAndTransactionStorage() {
        helper.createDatabase(TEST_DATABASE, 3).apply {
            execSQL(
                """
                INSERT INTO notes (
                    id, title, body, category, projectId, pinned, archived,
                    createdAt, updatedAt, tags
                ) VALUES (
                    'kept-note', 'Existing note', 'Existing body', 'Note', NULL,
                    1, 0, 100, 200, 'legacy'
                )
                """.trimIndent()
            )
            close()
        }

        val migrated = helper.runMigrationsAndValidate(
            TEST_DATABASE,
            4,
            true,
            NotesDatabase.MIGRATION_3_4
        )
        try {
            migrated.query(
                "SELECT title, body, tags, reminderAt, paperColorKey FROM notes WHERE id = 'kept-note'"
            ).use { cursor ->
                assertTrue(cursor.moveToFirst())
                assertEquals("Existing note", cursor.getString(0))
                assertEquals("Existing body", cursor.getString(1))
                assertEquals("legacy", cursor.getString(2))
                assertTrue(cursor.isNull(3))
                assertEquals("DEFAULT", cursor.getString(4))
            }
            migrated.query("SELECT COUNT(*) FROM transactions").use { cursor ->
                assertTrue(cursor.moveToFirst())
                assertEquals(0, cursor.getInt(0))
            }
            migrated.execSQL(
                """
                INSERT INTO transactions (
                    id, title, amountMinor, type, category,
                    occurredAt, createdAt, updatedAt
                ) VALUES ('tx-1', 'Food', 5025, 'EXPENSE', 'Food', 300, 300, 300)
                """.trimIndent()
            )
            migrated.query("SELECT amountMinor, noteText FROM transactions WHERE id = 'tx-1'").use { cursor ->
                assertTrue(cursor.moveToFirst())
                assertEquals(5025L, cursor.getLong(0))
                assertEquals("", cursor.getString(1))
            }
            migrated.execSQL("INSERT INTO transactions (id, title, amountMinor, type, category, occurredAt, createdAt, updatedAt) VALUES ('tx-2', 'Salary', 10000, 'INCOME', 'Salary', 400, 400, 400)")
            migrated.query("SELECT SUM(amountMinor) FROM transactions WHERE type = 'EXPENSE' AND occurredAt >= 0 AND occurredAt < 1000").use { cursor ->
                assertTrue(cursor.moveToFirst())
                assertEquals(5025L, cursor.getLong(0))
            }
        } finally {
            migrated.close()
            InstrumentationRegistry.getInstrumentation().targetContext.deleteDatabase(TEST_DATABASE)
        }
    }

    @Test fun versionFourRebuildsFtsAndIndexesTagsWithoutLosingNotes() {
        helper.createDatabase(TEST_DATABASE, 4).apply {
            execSQL(
                "INSERT INTO notes (id, title, body, category, projectId, pinned, archived, createdAt, updatedAt, tags, reminderAt, paperColorKey) " +
                    "VALUES ('tag-note', 'Visible title', 'Visible body', 'Note', NULL, 0, 0, 10, 20, 'migrationtag', NULL, 'DEFAULT')"
            )
            close()
        }
        val migrated = helper.runMigrationsAndValidate(TEST_DATABASE, 5, true, NotesDatabase.MIGRATION_4_5)
        try {
            migrated.query("SELECT title, tags FROM notes WHERE id = 'tag-note'").use { cursor ->
                assertTrue(cursor.moveToFirst())
                assertEquals("Visible title", cursor.getString(0))
                assertEquals("migrationtag", cursor.getString(1))
            }
            migrated.query("SELECT docid FROM notes_fts WHERE notes_fts MATCH 'migrationtag'").use { cursor ->
                assertTrue("Tags must be included in FTS4 after migration", cursor.moveToFirst())
            }
        } finally {
            migrated.close()
            InstrumentationRegistry.getInstrumentation().targetContext.deleteDatabase(TEST_DATABASE)
        }
    }

    private companion object {
        const val TEST_DATABASE = "thoughtsdrafts-v4-migration-test.db"
    }
}
