package com.budgetec.data

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface TransactionDao {
    @Query("SELECT * FROM transactions ORDER BY createdAt DESC")
    fun all(): Flow<List<Transaction>>

    @Query("SELECT COALESCE(SUM(amount), 0) FROM transactions WHERE createdAt BETWEEN :start AND :end")
    fun sumBetween(start: Long, end: Long): Flow<Int>

    @Query("SELECT * FROM transactions WHERE id = :id")
    suspend fun byId(id: Long): Transaction?

    @Insert
    suspend fun insert(t: Transaction): Long

    @Update
    suspend fun update(t: Transaction)

    @Delete
    suspend fun delete(t: Transaction)
}

@Dao
interface CategoryDao {
    @Query("SELECT * FROM categories ORDER BY parentId IS NOT NULL, name COLLATE NOCASE")
    fun all(): Flow<List<Category>>

    @Query("SELECT * FROM categories ORDER BY parentId IS NOT NULL, name COLLATE NOCASE")
    suspend fun allOnce(): List<Category>

    @Query("SELECT * FROM categories WHERE name COLLATE NOCASE = :name AND ((parentId = :parentId) OR (parentId IS NULL AND :parentId IS NULL)) LIMIT 1")
    suspend fun byName(name: String, parentId: Long?): Category?

    @Insert
    suspend fun insert(category: Category): Long

    @Insert
    suspend fun insertAll(categories: List<Category>)
}

@Dao
interface BudgetDao {
    @Query("SELECT * FROM budgets WHERE yearMonth = :yearMonth")
    fun byMonth(yearMonth: String): Flow<Budget?>

    @Query("SELECT * FROM budgets ORDER BY yearMonth DESC")
    fun all(): Flow<List<Budget>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(b: Budget)
}
