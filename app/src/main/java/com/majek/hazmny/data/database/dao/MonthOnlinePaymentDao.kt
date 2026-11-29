package com.majek.hazmny.data.database.dao

import androidx.room.Dao
import androidx.room.Delete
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
    suspend fun insertAll(vararg payments: MonthOnlinePayment)

    @Update
    suspend fun update(payment: MonthOnlinePayment)

    @Delete
    suspend fun delete(payment: MonthOnlinePayment)

    @Query("SELECT * FROM MonthOnlinePayment WHERE monthId = :monthId")
    suspend fun getByMonth(monthId: Long): List<MonthOnlinePayment>

    @Query("SELECT * FROM MonthOnlinePayment WHERE monthId = :monthId AND obligationId = :obligationId")
    suspend fun getByMonthAndObligation(monthId: Long, obligationId: Long): MonthOnlinePayment?

    @Query("""
        SELECT mop.*, o.name as obligationName, o.amount as obligationAmount
        FROM MonthOnlinePayment mop
        JOIN OnlineObligation o ON mop.obligationId = o.id
        WHERE mop.monthId = :monthId
        ORDER BY o.priority DESC, o.name ASC
    """)
    suspend fun getPaymentsWithObligationNames(monthId: Long): List<MonthOnlinePaymentWithObligation>

    @Query("UPDATE MonthOnlinePayment SET isPaid = 1, paidDate = :paidDate, updatedAt = :updatedAt WHERE id = :id")
    suspend fun markPaid(id: Long, paidDate: LocalDate, updatedAt: LocalDate)

    /** Sum of what was actually paid online in a month (dashboard total). */
    @Query("SELECT COALESCE(SUM(amountPaid), 0) FROM MonthOnlinePayment WHERE monthId = :monthId AND isPaid = 1")
    suspend fun getTotalPaid(monthId: Long): Long

    @Query("SELECT COUNT(*) FROM MonthOnlinePayment WHERE monthId = :monthId AND isPaid = 1")
    suspend fun countPaid(monthId: Long): Int

    @Query("SELECT COUNT(*) FROM MonthOnlinePayment WHERE monthId = :monthId")
    suspend fun countByMonth(monthId: Long): Int

    data class MonthOnlinePaymentWithObligation(
        val id: Long,
        val monthId: Long,
        val obligationId: Long,
        val amountPaid: Long,
        val isPaid: Boolean,
        val paidDate: LocalDate?,
        val createdAt: LocalDate,
        val updatedAt: LocalDate,
        val obligationName: String,
        val obligationAmount: Long
    )
}