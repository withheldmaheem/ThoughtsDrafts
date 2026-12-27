package com.marufallammahim.thoughtsdrafts.data

import androidx.room.Dao
import androidx.room.Entity
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

/** Stores opaque metadata and ciphertext only; never an FTS content/index source. */
@Entity(tableName = "vault_notes")
data class VaultNoteEntity(
    @PrimaryKey val id: String,
    val ciphertext: String,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis()
)

@Dao
interface VaultDao {
    @Query("SELECT * FROM vault_notes ORDER BY updatedAt DESC")
    fun observeVaultNotes(): Flow<List<VaultNoteEntity>>

    @Query("SELECT * FROM vault_notes WHERE id = :id LIMIT 1")
    suspend fun getVaultNote(id: String): VaultNoteEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertVaultNote(note: VaultNoteEntity)

    @Query("DELETE FROM vault_notes WHERE id = :id")
    suspend fun deleteVaultNote(id: String)
}
