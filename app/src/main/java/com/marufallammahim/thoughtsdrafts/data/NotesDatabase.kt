package com.marufallammahim.thoughtsdrafts.data

import android.content.Context
import androidx.room.Dao
import androidx.room.Database
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import kotlinx.coroutines.flow.Flow

@Dao
interface NotesDao {
    @Query("SELECT * FROM notes WHERE archived = 0 ORDER BY pinned DESC, updatedAt DESC")
    fun observeNotes(): Flow<List<NoteEntity>>

    @Query("SELECT * FROM notes WHERE id = :id LIMIT 1")
    suspend fun getNote(id: String): NoteEntity?

    @Query("""
        SELECT notes.* FROM notes
        INNER JOIN notes_fts ON notes.rowid = notes_fts.docid
        WHERE notes_fts MATCH :matchQuery
        ORDER BY notes.updatedAt DESC
    """)
    fun searchNotes(matchQuery: String): Flow<List<NoteEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertNote(note: NoteEntity)

    @Query("DELETE FROM notes WHERE id = :id")
    suspend fun deleteNote(id: String)

    @Query("SELECT * FROM tasks ORDER BY completed ASC, updatedAt DESC")
    fun observeTasks(): Flow<List<TaskEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertTask(task: TaskEntity)

    @Query("UPDATE tasks SET completed = :completed, updatedAt = :updatedAt WHERE id = :id")
    suspend fun updateTaskCompletion(id: String, completed: Boolean, updatedAt: Long)
}

@Database(
    entities = [NoteEntity::class, NotesFtsEntity::class, VaultNoteEntity::class, TaskEntity::class],
    version = 2,
    exportSchema = true
)
abstract class NotesDatabase : RoomDatabase() {
    abstract fun notesDao(): NotesDao
    abstract fun vaultDao(): VaultDao

    companion object {
        val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                // First operation: fail closed before touching any v1 schema or data.
                val legacyVaultCount = db.query(
                    "SELECT COUNT(*) FROM notes WHERE inVault = 1"
                ).use { cursor ->
                    check(cursor.moveToFirst()) { "Unable to inspect legacy Vault rows" }
                    cursor.getLong(0)
                }
                check(legacyVaultCount == 0L) {
                    "Migration 1→2 aborted: legacy Vault rows require explicit secure recovery"
                }

                db.execSQL("""
                    CREATE TABLE IF NOT EXISTS vault_notes (
                        id TEXT NOT NULL, ciphertext TEXT NOT NULL,
                        createdAt INTEGER NOT NULL, updatedAt INTEGER NOT NULL,
                        PRIMARY KEY(id)
                    )
                """.trimIndent())
                db.execSQL("""
                    CREATE TABLE notes_new (
                        id TEXT NOT NULL, title TEXT NOT NULL, body TEXT NOT NULL,
                        category TEXT NOT NULL, projectId TEXT, pinned INTEGER NOT NULL,
                        archived INTEGER NOT NULL, createdAt INTEGER NOT NULL,
                        updatedAt INTEGER NOT NULL, PRIMARY KEY(id)
                    )
                """.trimIndent())
                db.execSQL("""
                    INSERT INTO notes_new (
                        id, title, body, category, projectId, pinned,
                        archived, createdAt, updatedAt
                    )
                    SELECT id, title, body, category, projectId, pinned,
                           archived, createdAt, updatedAt
                    FROM notes WHERE inVault = 0
                """.trimIndent())
                db.execSQL("DROP TABLE notes")
                db.execSQL("ALTER TABLE notes_new RENAME TO notes")

                db.execSQL("""
                    CREATE VIRTUAL TABLE IF NOT EXISTS notes_fts
                    USING FTS4(title TEXT NOT NULL, body TEXT NOT NULL,
                               content=notes, tokenize=unicode61)
                """.trimIndent())
                // These are Room's canonical external-content trigger names and statements.
                db.execSQL("""
                    CREATE TRIGGER IF NOT EXISTS room_fts_content_sync_notes_fts_BEFORE_UPDATE
                    BEFORE UPDATE ON notes BEGIN
                      DELETE FROM notes_fts WHERE docid = OLD.rowid;
                    END
                """.trimIndent())
                db.execSQL("""
                    CREATE TRIGGER IF NOT EXISTS room_fts_content_sync_notes_fts_BEFORE_DELETE
                    BEFORE DELETE ON notes BEGIN
                      DELETE FROM notes_fts WHERE docid = OLD.rowid;
                    END
                """.trimIndent())
                db.execSQL("""
                    CREATE TRIGGER IF NOT EXISTS room_fts_content_sync_notes_fts_AFTER_UPDATE
                    AFTER UPDATE ON notes BEGIN
                      INSERT INTO notes_fts(docid, title, body)
                      VALUES (NEW.rowid, NEW.title, NEW.body);
                    END
                """.trimIndent())
                db.execSQL("""
                    CREATE TRIGGER IF NOT EXISTS room_fts_content_sync_notes_fts_AFTER_INSERT
                    AFTER INSERT ON notes BEGIN
                      INSERT INTO notes_fts(docid, title, body)
                      VALUES (NEW.rowid, NEW.title, NEW.body);
                    END
                """.trimIndent())
                db.execSQL("INSERT INTO notes_fts(notes_fts) VALUES('rebuild')")
            }
        }

        @Volatile private var INSTANCE: NotesDatabase? = null

        fun get(context: Context): NotesDatabase = INSTANCE ?: synchronized(this) {
            INSTANCE ?: Room.databaseBuilder(
                context.applicationContext, NotesDatabase::class.java, "thoughtsdrafts.db"
            ).addMigrations(MIGRATION_1_2).build().also { INSTANCE = it }
        }
    }
}
