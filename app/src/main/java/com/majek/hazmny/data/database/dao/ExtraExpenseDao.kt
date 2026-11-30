package com.majek.hazmny.data.database.dao

import androidx.room.Dao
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

    @Update
    suspend fun update(expense: ExtraExpense)

    @Query(
        """
        SELECT * FROM ExtraExpense
        WHERE month_id = :monthId AND deleted_at IS NULL
        ORDER BY date DESC, created_at DESC
        """,
    )
    suspend fun getByMonth(monthId: Long): List<ExtraExpense>

    @Query("SELECT * FROM ExtraExpense WHERE id = :id")
    suspend fun getById(id: Long): ExtraExpense?

    @Query(
        """
        SELECT COALESCE(SUM(amount), 0) FROM ExtraExpense
        WHERE month_id = :monthId AND deleted_at IS NULL
        """,
    )
    suspend fun getTotalSpent(monthId: Long): Long

    @Query("UPDATE ExtraExpense SET deleted_at = :deletedAt, updated_at = :updatedAt WHERE id = :id")
    suspend fun softDelete(id: Long, deletedAt: LocalDate, updatedAt: LocalDate)
}
