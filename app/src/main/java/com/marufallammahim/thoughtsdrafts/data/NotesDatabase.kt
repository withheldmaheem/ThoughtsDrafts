package com.marufallammahim.thoughtsdrafts.data

import android.content.Context
import androidx.room.Dao
import androidx.room.Database
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.Transaction
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import kotlinx.coroutines.flow.Flow

@Dao
interface NotesDao {
    @Query("SELECT * FROM notes WHERE archived = 0 ORDER BY pinned DESC, updatedAt DESC")
    fun observeNotes(): Flow<List<NoteEntity>>

    @Query("SELECT * FROM notes WHERE archived = 1 ORDER BY updatedAt DESC")
    fun observeArchivedNotes(): Flow<List<NoteEntity>>

    @Query("SELECT * FROM notes WHERE id = :id LIMIT 1")
    suspend fun getNote(id: String): NoteEntity?

    @Query("SELECT * FROM notes WHERE archived = 0 AND reminderAt IS NOT NULL AND reminderAt > :now")
    suspend fun getFutureReminders(now: Long): List<NoteEntity>

    @Query("SELECT * FROM notes WHERE id = :id LIMIT 1")
    fun observeNoteById(id: String): Flow<NoteEntity?>

    @Query("""
        SELECT * FROM notes
        WHERE (:includeArchived = 1 OR archived = 0)
          AND (
            rowid IN (SELECT docid FROM notes_fts WHERE notes_fts MATCH :matchQuery)
            OR (:tagQuery != '' AND tags LIKE '%' || :tagQuery || '%')
          )
        ORDER BY updatedAt DESC
    """)
    fun searchNotes(matchQuery: String, tagQuery: String, includeArchived: Boolean): Flow<List<NoteEntity>>

    @Query("SELECT * FROM notes WHERE (:includeArchived = 1 OR archived = 0) AND (title LIKE '%' || :query || '%' OR body LIKE '%' || :query || '%' OR tags LIKE '%' || :query || '%') ORDER BY updatedAt DESC")
    fun searchNotesLike(query: String, includeArchived: Boolean): Flow<List<NoteEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertNote(note: NoteEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertNotes(notes: List<NoteEntity>)

    @Query("SELECT * FROM notes ORDER BY updatedAt DESC")
    suspend fun exportNotes(): List<NoteEntity>

    @Query("DELETE FROM notes WHERE id = :id")
    suspend fun deleteNote(id: String)

    @Query("SELECT * FROM tasks ORDER BY completed ASC, updatedAt DESC")
    fun observeTasks(): Flow<List<TaskEntity>>

    @Query("SELECT * FROM tasks WHERE id = :id LIMIT 1")
    suspend fun getTask(id: String): TaskEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertTask(task: TaskEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertTasks(tasks: List<TaskEntity>)

    @Query("DELETE FROM tasks WHERE id = :id")
    suspend fun deleteTask(id: String)

    @Query("SELECT * FROM tasks ORDER BY updatedAt DESC")
    suspend fun exportTasks(): List<TaskEntity>

    @Transaction
    suspend fun restoreSnapshot(notes: List<NoteEntity>, tasks: List<TaskEntity>) {
        upsertNotes(notes)
        upsertTasks(tasks)
    }

    @Query("UPDATE notes SET pinned = :pinned, archived = :archived, updatedAt = :updatedAt WHERE id = :id")
    suspend fun updateNoteFlags(id: String, pinned: Boolean, archived: Boolean, updatedAt: Long)

    @Query("UPDATE tasks SET completed = :completed, updatedAt = :updatedAt WHERE id = :id")
    suspend fun updateTaskCompletion(id: String, completed: Boolean, updatedAt: Long)
}

@Database(
    entities = [
        NoteEntity::class, NotesFtsEntity::class, VaultNoteEntity::class, TaskEntity::class,
        ProjectEntity::class, VoiceMemoEntity::class, TransactionEntity::class
    ],
    version = 5,
    exportSchema = true
)
abstract class NotesDatabase : RoomDatabase() {
    abstract fun notesDao(): NotesDao
    abstract fun vaultDao(): VaultDao
    abstract fun projectDao(): ProjectDao
    abstract fun voiceMemoDao(): VoiceMemoDao
    abstract fun transactionDao(): TransactionDao

    companion object {
        val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                val legacyVaultCount = db.query("SELECT COUNT(*) FROM notes WHERE inVault = 1").use { cursor ->
                    check(cursor.moveToFirst()) { "Unable to inspect legacy Vault rows" }
                    cursor.getLong(0)
                }
                check(legacyVaultCount == 0L) {
                    "Migration 1->2 aborted: legacy Vault rows require explicit secure recovery"
                }
                db.execSQL("CREATE TABLE IF NOT EXISTS vault_notes (id TEXT NOT NULL, ciphertext TEXT NOT NULL, createdAt INTEGER NOT NULL, updatedAt INTEGER NOT NULL, PRIMARY KEY(id))")
                db.execSQL("CREATE TABLE notes_new (id TEXT NOT NULL, title TEXT NOT NULL, body TEXT NOT NULL, category TEXT NOT NULL, projectId TEXT, pinned INTEGER NOT NULL, archived INTEGER NOT NULL, createdAt INTEGER NOT NULL, updatedAt INTEGER NOT NULL, PRIMARY KEY(id))")
                db.execSQL("INSERT INTO notes_new (id, title, body, category, projectId, pinned, archived, createdAt, updatedAt) SELECT id, title, body, category, projectId, pinned, archived, createdAt, updatedAt FROM notes WHERE inVault = 0")
                db.execSQL("DROP TABLE notes")
                db.execSQL("ALTER TABLE notes_new RENAME TO notes")
                db.execSQL("CREATE VIRTUAL TABLE IF NOT EXISTS notes_fts USING FTS4(title TEXT NOT NULL, body TEXT NOT NULL, tokenize=unicode61, content=notes)")
                db.execSQL("CREATE TRIGGER IF NOT EXISTS room_fts_content_sync_notes_fts_BEFORE_UPDATE BEFORE UPDATE ON notes BEGIN DELETE FROM notes_fts WHERE docid=OLD.rowid; END")
                db.execSQL("CREATE TRIGGER IF NOT EXISTS room_fts_content_sync_notes_fts_BEFORE_DELETE BEFORE DELETE ON notes BEGIN DELETE FROM notes_fts WHERE docid=OLD.rowid; END")
                db.execSQL("CREATE TRIGGER IF NOT EXISTS room_fts_content_sync_notes_fts_AFTER_UPDATE AFTER UPDATE ON notes BEGIN INSERT INTO notes_fts(docid, title, body) VALUES (NEW.rowid, NEW.title, NEW.body); END")
                db.execSQL("CREATE TRIGGER IF NOT EXISTS room_fts_content_sync_notes_fts_AFTER_INSERT AFTER INSERT ON notes BEGIN INSERT INTO notes_fts(docid, title, body) VALUES (NEW.rowid, NEW.title, NEW.body); END")
                db.execSQL("INSERT INTO notes_fts(notes_fts) VALUES('rebuild')")
            }
        }

        val MIGRATION_2_3 = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE notes ADD COLUMN tags TEXT NOT NULL DEFAULT ''")
                db.execSQL("CREATE TABLE IF NOT EXISTS projects (id TEXT NOT NULL, name TEXT NOT NULL, archived INTEGER NOT NULL, createdAt INTEGER NOT NULL, updatedAt INTEGER NOT NULL, PRIMARY KEY(id))")
                db.execSQL("CREATE TABLE IF NOT EXISTS voice_memos (id TEXT NOT NULL, noteId TEXT NOT NULL, filePath TEXT NOT NULL, createdAt INTEGER NOT NULL, PRIMARY KEY(id))")
                db.execSQL("CREATE INDEX IF NOT EXISTS index_voice_memos_noteId ON voice_memos(noteId)")
            }
        }

        val MIGRATION_3_4 = object : Migration(3, 4) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE notes ADD COLUMN reminderAt INTEGER")
                db.execSQL("ALTER TABLE notes ADD COLUMN paperColorKey TEXT NOT NULL DEFAULT 'DEFAULT'")
                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS transactions (" +
                        "id TEXT NOT NULL, title TEXT NOT NULL, amountMinor INTEGER NOT NULL, " +
                        "type TEXT NOT NULL, category TEXT NOT NULL, noteText TEXT NOT NULL DEFAULT '', " +
                        "occurredAt INTEGER NOT NULL, createdAt INTEGER NOT NULL, updatedAt INTEGER NOT NULL, " +
                        "PRIMARY KEY(id))"
                )
                db.execSQL("CREATE INDEX IF NOT EXISTS index_transactions_occurredAt ON transactions(occurredAt)")
                db.execSQL("CREATE INDEX IF NOT EXISTS index_transactions_type ON transactions(type)")
            }
        }

        val MIGRATION_4_5 = object : Migration(4, 5) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("DROP TRIGGER IF EXISTS room_fts_content_sync_notes_fts_BEFORE_UPDATE")
                db.execSQL("DROP TRIGGER IF EXISTS room_fts_content_sync_notes_fts_BEFORE_DELETE")
                db.execSQL("DROP TRIGGER IF EXISTS room_fts_content_sync_notes_fts_AFTER_UPDATE")
                db.execSQL("DROP TRIGGER IF EXISTS room_fts_content_sync_notes_fts_AFTER_INSERT")
                db.execSQL("DROP TABLE IF EXISTS notes_fts")
                db.execSQL("CREATE VIRTUAL TABLE notes_fts USING FTS4(title TEXT NOT NULL, body TEXT NOT NULL, tags TEXT NOT NULL, tokenize=unicode61, content=notes)")
                db.execSQL("CREATE TRIGGER room_fts_content_sync_notes_fts_BEFORE_UPDATE BEFORE UPDATE ON notes BEGIN DELETE FROM notes_fts WHERE docid=OLD.rowid; END")
                db.execSQL("CREATE TRIGGER room_fts_content_sync_notes_fts_BEFORE_DELETE BEFORE DELETE ON notes BEGIN DELETE FROM notes_fts WHERE docid=OLD.rowid; END")
                db.execSQL("CREATE TRIGGER room_fts_content_sync_notes_fts_AFTER_UPDATE AFTER UPDATE ON notes BEGIN INSERT INTO notes_fts(docid, title, body, tags) VALUES (NEW.rowid, NEW.title, NEW.body, NEW.tags); END")
                db.execSQL("CREATE TRIGGER room_fts_content_sync_notes_fts_AFTER_INSERT AFTER INSERT ON notes BEGIN INSERT INTO notes_fts(docid, title, body, tags) VALUES (NEW.rowid, NEW.title, NEW.body, NEW.tags); END")
                db.execSQL("INSERT INTO notes_fts(notes_fts) VALUES('rebuild')")
            }
        }

        @Volatile private var INSTANCE: NotesDatabase? = null

        fun get(context: Context): NotesDatabase = INSTANCE ?: synchronized(this) {
            INSTANCE ?: Room.databaseBuilder(
                context.applicationContext, NotesDatabase::class.java, "thoughtsdrafts.db"
            ).addMigrations(MIGRATION_1_2, MIGRATION_2_3, MIGRATION_3_4, MIGRATION_4_5).build().also { INSTANCE = it }
        }
    }
}
