package com.marufallammahim.thoughtsdrafts.data

import androidx.room.Dao
import androidx.room.Entity
import androidx.room.Index
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Entity(tableName = "voice_memos", indices = [Index(value = ["noteId"])])
data class VoiceMemoEntity(
    @PrimaryKey val id: String,
    val noteId: String,
    val filePath: String,
    val createdAt: Long = System.currentTimeMillis()
)

@Dao
interface VoiceMemoDao {
    @Query("SELECT * FROM voice_memos WHERE noteId = :noteId ORDER BY createdAt DESC")
    fun observeForNote(noteId: String): Flow<List<VoiceMemoEntity>>

    @Query("SELECT * FROM voice_memos WHERE noteId = :noteId ORDER BY createdAt DESC")
    suspend fun getForNote(noteId: String): List<VoiceMemoEntity>

    @Query("SELECT * FROM voice_memos WHERE id = :id LIMIT 1")
    suspend fun get(id: String): VoiceMemoEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(memo: VoiceMemoEntity)

    @Query("DELETE FROM voice_memos WHERE id = :id")
    suspend fun delete(id: String)

    @Query("DELETE FROM voice_memos WHERE noteId = :noteId")
    suspend fun deleteForNote(noteId: String)
}
