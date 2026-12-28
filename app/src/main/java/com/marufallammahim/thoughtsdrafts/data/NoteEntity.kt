package com.marufallammahim.thoughtsdrafts.data

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.Fts4
import androidx.room.FtsOptions
import androidx.room.PrimaryKey

/** Searchable, non-Vault note content. */
@Entity(tableName = "notes")
data class NoteEntity(
    @PrimaryKey val id: String,
    val title: String,
    val body: String,
    val category: String = "Note",
    val projectId: String? = null,
    val pinned: Boolean = false,
    val archived: Boolean = false,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis(),
    @ColumnInfo(defaultValue = "''") val tags: String = "",
    val reminderAt: Long? = null,
    @ColumnInfo(defaultValue = "'DEFAULT'") val paperColorKey: String = "DEFAULT"
)

@Fts4(contentEntity = NoteEntity::class, tokenizer = FtsOptions.TOKENIZER_UNICODE61)
@Entity(tableName = "notes_fts")
data class NotesFtsEntity(val title: String, val body: String, val tags: String)

@Entity(tableName = "tasks")
data class TaskEntity(
    @PrimaryKey val id: String,
    val title: String,
    val completed: Boolean = false,
    val priority: Int = 0,
    val dueAt: Long? = null,
    val category: String = "Personal",
    val updatedAt: Long = System.currentTimeMillis()
)
