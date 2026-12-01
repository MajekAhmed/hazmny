package com.majek.hazmny.data.database.dao

import androidx.room.ColumnInfo
import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.majek.hazmny.data.database.entities.MonthObligationPayment
import com.majek.hazmny.data.database.entities.PaymentMethod
import java.time.LocalDate

/**
 * DAO for the monthly payment rows of fixed obligations (online and cash).
 * The SQL table is still `MonthOnlinePayment` (legacy name, see
 * [com.majek.hazmny.data.database.entities.FixedObligation]).
 */
@Dao
interface MonthObligationPaymentDao {

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(payment: MonthObligationPayment): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(payments: List<MonthObligationPayment>)

    @Update
    suspend fun update(payment: MonthObligationPayment)

    @Query("SELECT * FROM MonthOnlinePayment WHERE id = :id")
    suspend fun getById(id: Long): MonthObligationPayment?

    @Query("SELECT * FROM MonthOnlinePayment WHERE month_id = :monthId")
    suspend fun getByMonth(monthId: Long): List<MonthObligationPayment>

    @Query(
        """
        SELECT * FROM MonthOnlinePayment
        WHERE month_id = :monthId AND payment_method = :method
        ORDER BY id ASC
        """,
    )
    suspend fun getByMonthAndMethod(monthId: Long, method: PaymentMethod): List<MonthObligationPayment>

    @Query("SELECT * FROM MonthOnlinePayment WHERE month_id = :monthId AND obligation_id = :obligationId")
    suspend fun getByMonthAndObligation(monthId: Long, obligationId: Long): MonthObligationPayment?

    @Query(
        """
        SELECT mop.id, mop.month_id, mop.obligation_id, mop.amount_paid, mop.is_paid, mop.payment_method,
               mop.paid_date, mop.created_at, mop.updated_at,
               o.name AS obligation_name, o.amount AS obligation_amount
        FROM MonthOnlinePayment mop
        JOIN OnlineObligation o ON mop.obligation_id = o.id
        WHERE mop.month_id = :monthId AND mop.payment_method = :method
        ORDER BY o.priority DESC, o.name ASC
        """,
    )
    suspend fun getPaymentsWithObligationNames(
        monthId: Long,
        method: PaymentMethod,
    ): List<MonthObligationPaymentWithObligation>

    @Query(
        """
        UPDATE MonthOnlinePayment
        SET is_paid = 1, paid_date = :paidDate, updated_at = :updatedAt
        WHERE id = :id
        """,
    )
    suspend fun markPaid(id: Long, paidDate: LocalDate, updatedAt: LocalDate)

    @Query(
        """
        UPDATE MonthOnlinePayment
        SET is_paid = 0, paid_date = NULL, updated_at = :updatedAt
        WHERE id = :id
        """,
    )
    suspend fun markUnpaid(id: Long, updatedAt: LocalDate)

    /** Sum of what was actually paid in a month, by payment method. */
    @Query(
        """
        SELECT COALESCE(SUM(amount_paid), 0) FROM MonthOnlinePayment
        WHERE month_id = :monthId AND is_paid = 1 AND payment_method = :method
        """,
    )
    suspend fun getTotalPaid(monthId: Long, method: PaymentMethod): Long

    /** Sum of everything due in a month (paid or not), by payment method. */
    @Query(
        """
        SELECT COALESCE(SUM(amount_paid), 0) FROM MonthOnlinePayment
        WHERE month_id = :monthId AND payment_method = :method
        """,
    )
    suspend fun getTotalDue(monthId: Long, method: PaymentMethod): Long

    @Query(
        """
        SELECT COUNT(*) FROM MonthOnlinePayment
        WHERE month_id = :monthId AND is_paid = 1 AND payment_method = :method
        """,
    )
    suspend fun countPaid(monthId: Long, method: PaymentMethod): Int

    @Query(
        """
        SELECT COUNT(*) FROM MonthOnlinePayment
        WHERE month_id = :monthId AND payment_method = :method
        """,
    )
    suspend fun countByMonth(monthId: Long, method: PaymentMethod): Int

    data class MonthObligationPaymentWithObligation(
        val id: Long,
        @ColumnInfo(name = "month_id") val monthId: Long,
        @ColumnInfo(name = "obligation_id") val obligationId: Long,
        @ColumnInfo(name = "amount_paid") val amountPaid: Long,
        @ColumnInfo(name = "is_paid") val isPaid: Boolean,
        @ColumnInfo(name = "payment_method") val paymentMethod: PaymentMethod,
        @ColumnInfo(name = "paid_date") val paidDate: LocalDate?,
        @ColumnInfo(name = "created_at") val createdAt: LocalDate,
        @ColumnInfo(name = "updated_at") val updatedAt: LocalDate,
        @ColumnInfo(name = "obligation_name") val obligationName: String,
        @ColumnInfo(name = "obligation_amount") val obligationAmount: Long,
    )
}
