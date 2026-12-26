package com.marufallammahim.thoughtsdrafts.data

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "notes")
data class NoteEntity(
    @PrimaryKey val id: String,
    val title: String,
    val body: String,
    val category: String = "Note",
    val projectId: String? = null,
    val pinned: Boolean = false,
    val inVault: Boolean = false,
    val archived: Boolean = false,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis()
)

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
