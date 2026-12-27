package com.marufallammahim.thoughtsdrafts.data

import androidx.room.Dao
import androidx.room.Entity
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Entity(tableName = "projects")
data class ProjectEntity(
    @PrimaryKey val id: String,
    val name: String,
    val archived: Boolean = false,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis()
)

@Dao
interface ProjectDao {
    @Query("SELECT * FROM projects WHERE archived = 0 ORDER BY updatedAt DESC")
    fun observeProjects(): Flow<List<ProjectEntity>>

    @Query("SELECT * FROM projects WHERE archived = 1 ORDER BY updatedAt DESC")
    fun observeArchivedProjects(): Flow<List<ProjectEntity>>

    @Query("SELECT * FROM projects WHERE id = :id LIMIT 1")
    suspend fun getProject(id: String): ProjectEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertProject(project: ProjectEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertProjects(projects: List<ProjectEntity>)

    @Query("SELECT * FROM projects ORDER BY updatedAt DESC")
    suspend fun exportProjects(): List<ProjectEntity>

    @Query("UPDATE projects SET name = :name, updatedAt = :updatedAt WHERE id = :id")
    suspend fun renameProject(id: String, name: String, updatedAt: Long)

    @Query("UPDATE projects SET archived = 1, updatedAt = :updatedAt WHERE id = :id")
    suspend fun archiveProject(id: String, updatedAt: Long)

    @Query("UPDATE projects SET archived = 0, updatedAt = :updatedAt WHERE id = :id")
    suspend fun unarchiveProject(id: String, updatedAt: Long)

    @Query("UPDATE notes SET projectId = NULL, updatedAt = :updatedAt WHERE projectId = :id")
    suspend fun detachNotes(id: String, updatedAt: Long)

    @Query("DELETE FROM projects WHERE id = :id")
    suspend fun deleteProject(id: String)

    @Query("SELECT COUNT(*) FROM notes WHERE projectId = :id AND archived = 0")
    fun observeActiveNoteCount(id: String): Flow<Int>

    @Query("SELECT COUNT(*) FROM notes WHERE projectId = :id AND archived = 0")
    suspend fun activeNoteCount(id: String): Int
}
