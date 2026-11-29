package com.majek.hazmny.data.database.dao

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.majek.hazmny.data.database.entities.ExtraExpense
import java.time.LocalDate

@Dao
interface ExtraExpenseDao {

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(expense: ExtraExpense): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(vararg expenses: ExtraExpense)

    @Update
    suspend fun update(expense: ExtraExpense)

    @Delete
    suspend fun delete(expense: ExtraExpense)

    @Query("SELECT * FROM ExtraExpense WHERE monthId = :monthId AND deletedAt IS NULL ORDER BY date DESC, createdAt DESC")
    suspend fun getByMonth(monthId: Long): List<ExtraExpense>

    @Query("SELECT * FROM ExtraExpense WHERE id = :id")
    suspend fun getById(id: Long): ExtraExpense?

    @Query("""
        SELECT COALESCE(SUM(amount), 0) as total
        FROM ExtraExpense
        WHERE monthId = :monthId AND deletedAt IS NULL
    """)
    suspend fun getTotalSpent(monthId: Long): Long

    @Query("UPDATE ExtraExpense SET deletedAt = :deletedAt, updatedAt = :updatedAt WHERE id = :id")
    suspend fun softDelete(id: Long, deletedAt: LocalDate, updatedAt: LocalDate)
}