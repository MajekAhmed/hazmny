package com.majek.hazmny.data.database.dao

import androidx.room.ColumnInfo
import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.majek.hazmny.data.database.entities.MonthOnlinePayment
import java.time.LocalDate

@Dao
interface MonthOnlinePaymentDao {

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(payment: MonthOnlinePayment): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(payments: List<MonthOnlinePayment>)

    @Update
    suspend fun update(payment: MonthOnlinePayment)

    @Query("SELECT * FROM MonthOnlinePayment WHERE id = :id")
    suspend fun getById(id: Long): MonthOnlinePayment?

    @Query("SELECT * FROM MonthOnlinePayment WHERE month_id = :monthId")
    suspend fun getByMonth(monthId: Long): List<MonthOnlinePayment>

    @Query("SELECT * FROM MonthOnlinePayment WHERE month_id = :monthId AND obligation_id = :obligationId")
    suspend fun getByMonthAndObligation(monthId: Long, obligationId: Long): MonthOnlinePayment?

    @Query(
        """
        SELECT mop.id, mop.month_id, mop.obligation_id, mop.amount_paid, mop.is_paid, mop.paid_date,
               mop.created_at, mop.updated_at,
               o.name AS obligation_name, o.amount AS obligation_amount
        FROM MonthOnlinePayment mop
        JOIN OnlineObligation o ON mop.obligation_id = o.id
        WHERE mop.month_id = :monthId
        ORDER BY o.priority DESC, o.name ASC
        """,
    )
    suspend fun getPaymentsWithObligationNames(monthId: Long): List<MonthOnlinePaymentWithObligation>

    @Query("UPDATE MonthOnlinePayment SET is_paid = 1, paid_date = :paidDate, updated_at = :updatedAt WHERE id = :id")
    suspend fun markPaid(id: Long, paidDate: LocalDate, updatedAt: LocalDate)

    @Query("UPDATE MonthOnlinePayment SET is_paid = 0, paid_date = NULL, updated_at = :updatedAt WHERE id = :id")
    suspend fun markUnpaid(id: Long, updatedAt: LocalDate)

    /** Sum of what was actually paid online in a month. */
    @Query("SELECT COALESCE(SUM(amount_paid), 0) FROM MonthOnlinePayment WHERE month_id = :monthId AND is_paid = 1")
    suspend fun getTotalPaid(monthId: Long): Long

    /** Sum of everything due online in a month (paid or not). */
    @Query("SELECT COALESCE(SUM(amount_paid), 0) FROM MonthOnlinePayment WHERE month_id = :monthId")
    suspend fun getTotalDue(monthId: Long): Long

    @Query("SELECT COUNT(*) FROM MonthOnlinePayment WHERE month_id = :monthId AND is_paid = 1")
    suspend fun countPaid(monthId: Long): Int

    @Query("SELECT COUNT(*) FROM MonthOnlinePayment WHERE month_id = :monthId")
    suspend fun countByMonth(monthId: Long): Int

    data class MonthOnlinePaymentWithObligation(
        val id: Long,
        @ColumnInfo(name = "month_id") val monthId: Long,
        @ColumnInfo(name = "obligation_id") val obligationId: Long,
        @ColumnInfo(name = "amount_paid") val amountPaid: Long,
        @ColumnInfo(name = "is_paid") val isPaid: Boolean,
        @ColumnInfo(name = "paid_date") val paidDate: LocalDate?,
        @ColumnInfo(name = "created_at") val createdAt: LocalDate,
        @ColumnInfo(name = "updated_at") val updatedAt: LocalDate,
        @ColumnInfo(name = "obligation_name") val obligationName: String,
        @ColumnInfo(name = "obligation_amount") val obligationAmount: Long,
    )
}
