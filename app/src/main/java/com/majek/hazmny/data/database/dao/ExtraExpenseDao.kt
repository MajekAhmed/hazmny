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
        """
    )
    suspend fun getByMonth(monthId: Long): List<ExtraExpense>

    /** The month's extra expenses in the same shape as envelope spends. */
    @Query(
        """
        SELECT x.id AS id, x.description AS description, x.amount AS amountPiastres,
               x.date AS date, NULL AS envelopeName, 1 AS isExtra, 0 AS isOnline,
               x.payment_method AS paymentMethod
        FROM ExtraExpense x
        WHERE x.month_id = :monthId AND x.deleted_at IS NULL
        ORDER BY x.date DESC, x.id DESC
        """
    )
    suspend fun getActivityForMonth(monthId: Long): List<ActivityRow>

    /** Every extra expense in every month, newest first. */
    @Query(
        """
        SELECT x.id AS id, x.description AS description, x.amount AS amountPiastres,
               x.date AS date, CAST(NULL AS TEXT) AS envelopeName, 1 AS isExtra, 0 AS isOnline,
               m.id AS monthId, COALESCE(m.label_month, m.month) AS labelMonth,
               COALESCE(m.label_year, m.year) AS labelYear
        FROM ExtraExpense x
        INNER JOIN Month m ON m.id = x.month_id
        WHERE x.deleted_at IS NULL
        ORDER BY x.date DESC, x.id DESC
        LIMIT :limit
        """
    )
    suspend fun getActivityAll(limit: Int): List<DatedActivityRow>

    @Query("SELECT * FROM ExtraExpense WHERE id = :id")
    suspend fun getById(id: Long): ExtraExpense?

    /**
     * اللي اتصرف فعلًا: المصروف بتاريخ بعد النهارده لسه ما حصلش، فمش داخل في «منصرف الشهر»
     * ولا في متوسط اليوم.
     */
    @Query(
        """
        SELECT COALESCE(SUM(amount), 0) FROM ExtraExpense
        WHERE month_id = :monthId AND deleted_at IS NULL AND date <= :today
        """
    )
    suspend fun getTotalSpent(monthId: Long, today: java.time.LocalDate): Long

    /** What went from one payment method in the month's extra expenses. */
    @Query(
        """
        SELECT COALESCE(SUM(amount), 0) FROM ExtraExpense
        WHERE month_id = :monthId AND deleted_at IS NULL AND payment_method = :method
        """
    )
    suspend fun getTotalByPaymentMethod(monthId: Long, method: String): Long

    @Query("UPDATE ExtraExpense SET deleted_at = :deletedAt, updated_at = :updatedAt WHERE id = :id")
    suspend fun softDelete(id: Long, deletedAt: LocalDate, updatedAt: LocalDate)

    /** Puts a row back exactly as it was: the undo behind a delete. */
    @Query("UPDATE ExtraExpense SET deleted_at = NULL, updated_at = :updatedAt WHERE id = :id")
    suspend fun restore(id: Long, updatedAt: LocalDate)

    /**
     * Every row, including the ones hidden from the screens, for the backup file: a copy
     * that leaves out a deleted row would restore a different app than the one he had.
     */
    @Query("SELECT * FROM ExtraExpense")
    suspend fun getAllForBackup(): List<ExtraExpense>
}
