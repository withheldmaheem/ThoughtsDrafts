package com.marufallammahim.thoughtsdrafts.data

import androidx.room.ColumnInfo
import androidx.room.Dao
import androidx.room.Entity
import androidx.room.Index
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.Transaction
import kotlinx.coroutines.flow.Flow

@Entity(
    tableName = "transactions",
    indices = [Index(value = ["occurredAt"]), Index(value = ["type"])]
)
data class TransactionEntity(
    @PrimaryKey val id: String,
    val title: String,
    /** Integer minor currency units. Never store currency amounts as floating point. */
    val amountMinor: Long,
    val type: String,
    val category: String,
    @ColumnInfo(defaultValue = "''") val noteText: String = "",
    val occurredAt: Long,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis()
) {
    init {
        require(title.isNotBlank()) { "Transaction title must not be blank" }
        require(amountMinor > 0L) { "Transaction amount must be positive" }
        require(type == TYPE_INCOME || type == TYPE_EXPENSE) { "Transaction type must be INCOME or EXPENSE" }
        require(category in CATEGORIES) { "Unsupported transaction category" }
    }

    companion object {
        const val TYPE_INCOME = "INCOME"
        const val TYPE_EXPENSE = "EXPENSE"
        val CATEGORIES = setOf("Food", "Travel", "Groceries", "Bills", "Salary", "Other")
    }
}

@Dao
interface TransactionDao {
    @Query(
        "SELECT * FROM transactions " +
            "WHERE occurredAt >= :startMillis AND occurredAt < :endMillis " +
            "ORDER BY occurredAt DESC"
    )
    fun observeByMonth(startMillis: Long, endMillis: Long): Flow<List<TransactionEntity>>

    @Query(
        "SELECT SUM(amountMinor) FROM transactions " +
            "WHERE occurredAt >= :startMillis AND occurredAt < :endMillis AND type = :type"
    )
    fun observeSumByType(startMillis: Long, endMillis: Long, type: String): Flow<Long?>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entity: TransactionEntity)

    @Query("SELECT * FROM transactions WHERE id = :id LIMIT 1")
    suspend fun getById(id: String): TransactionEntity?

    @Query("DELETE FROM transactions WHERE id = :id")
    suspend fun delete(id: String)

    @Query("SELECT * FROM transactions ORDER BY occurredAt DESC")
    suspend fun getAll(): List<TransactionEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(items: List<TransactionEntity>)

    @Transaction
    suspend fun restore(items: List<TransactionEntity>) {
        upsertAll(items)
    }
}
