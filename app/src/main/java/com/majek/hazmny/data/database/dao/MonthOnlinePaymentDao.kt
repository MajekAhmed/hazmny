package com.majek.hazmny.data.database.dao

import androidx.room.ColumnInfo
import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.majek.hazmny.data.database.dao.MonthEnvelopeDao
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

    @Query("SELECT * FROM MonthOnlinePayment WHERE month_id = :monthId")
    suspend fun getByMonth(monthId: Long): List<MonthOnlinePayment>

    /** صف واحد برقمه: تعديل مبلغ فاتورة في شهر معيّن بيحتاجه. */
    @Query("SELECT * FROM MonthOnlinePayment WHERE id = :id")
    suspend fun getById(id: Long): MonthOnlinePayment?

    @Query("SELECT * FROM MonthOnlinePayment WHERE month_id = :monthId AND obligation_id = :obligationId")
    suspend fun getByMonthAndObligation(monthId: Long, obligationId: Long): MonthOnlinePayment?

    @Query(
        """
        SELECT mop.id, mop.month_id, mop.obligation_id, mop.amount_paid, mop.is_paid, mop.paid_date,
               mop.created_at, mop.updated_at, mop.payment_method,
               o.name AS obligation_name, o.amount AS obligation_amount
        FROM MonthOnlinePayment mop
        JOIN OnlineObligation o ON mop.obligation_id = o.id
        WHERE mop.month_id = :monthId AND o.envelope_id IS NULL
        ORDER BY o.priority DESC, o.name ASC
        """
    )
    suspend fun getPaymentsWithObligationNames(monthId: Long): List<MonthOnlinePaymentWithObligation>

    @Query("UPDATE MonthOnlinePayment SET is_paid = 1, paid_date = :paidDate, payment_method = :paymentMethod, updated_at = :updatedAt WHERE id = :id")
    suspend fun markPaid(
        id: Long,
        paidDate: LocalDate,
        updatedAt: LocalDate,
        paymentMethod: String? = null
    )

    @Query("UPDATE MonthOnlinePayment SET is_paid = 0, paid_date = NULL, updated_at = :updatedAt WHERE id = :id")
    suspend fun markUnpaid(id: Long, updatedAt: LocalDate)

    /**
     * اللي الشهر مديونه بره الأظرف بس: الالتزامات اللي من غير ظرف.
     *
     * الفاتورة اللي متحوّلة على ظرف بتتخصم جوه الظرف (ومخصصه متخصوم من الدخل أصلًا)،
     * فلو حسبناها هنا كمان كانت الفلوس هتخرج من الدخل مرتين.
     */
    @Query(
        """
        SELECT COALESCE(SUM(p.amount_paid), 0) FROM MonthOnlinePayment p
        INNER JOIN OnlineObligation o ON o.id = p.obligation_id
        WHERE p.month_id = :monthId AND o.envelope_id IS NULL
        """
    )
    suspend fun getTotalDueOutsideEnvelopes(monthId: Long): Long

    /** The same, المدفوع بس. */
    @Query(
        """
        SELECT COALESCE(SUM(p.amount_paid), 0) FROM MonthOnlinePayment p
        INNER JOIN OnlineObligation o ON o.id = p.obligation_id
        WHERE p.month_id = :monthId AND p.is_paid = 1 AND o.envelope_id IS NULL
          AND (p.paid_date IS NULL OR p.paid_date <= :today)
        """
    )
    suspend fun getTotalPaidOutsideEnvelopes(monthId: Long, today: java.time.LocalDate): Long

    /**
     * What each envelope paid of its own bills this month, keyed by the envelope template.
     * [envelopeDeleted] is 1 when the envelope was deleted afterwards: that money still left,
     * so it is counted under «بدون ظرف» instead of vanishing with the envelope.
     */
    @Query(
        """
        SELECT o.envelope_id AS envelopeId,
               COALESCE(SUM(p.amount_paid), 0) AS total,
               MAX(CASE WHEN e.deleted_at IS NULL THEN 0 ELSE 1 END) AS envelopeDeleted
        FROM MonthOnlinePayment p
        INNER JOIN OnlineObligation o ON o.id = p.obligation_id
        LEFT JOIN Envelope e ON e.id = o.envelope_id
        WHERE p.month_id = :monthId AND p.is_paid = 1 AND o.envelope_id IS NOT NULL
          AND (p.paid_date IS NULL OR p.paid_date <= :today)
        GROUP BY o.envelope_id
        """
    )
    suspend fun getPaidByEnvelope(
        monthId: Long,
        today: java.time.LocalDate
    ): List<EnvelopeChargedTotal>

    /**
     * بنود الظرف المتكررة: فواتير الشهر اللي متحوّلة على الظرف ده.
     *
     * دي بند جوه الظرف، مش فاتورة أون لاين: بتظهر في شاشته وبيعلّمها مسدد زي أي بند تاني،
     * وبتتولد لوحدها كل شهر لأن createMonth بيعمل صف لكل التزام مفعّل.
     */
    @Query(
        """
        SELECT p.id AS id, p.obligation_id AS obligationId, o.name AS name,
               p.amount_paid AS amountPaid, p.is_paid AS isPaid
        FROM MonthOnlinePayment p
        INNER JOIN OnlineObligation o ON o.id = p.obligation_id
        WHERE p.month_id = :monthId AND o.envelope_id = :envelopeId
          AND o.deleted_at IS NULL
        ORDER BY o.priority DESC, o.name ASC
        """
    )
    suspend fun getChargedToEnvelope(monthId: Long, envelopeId: Long): List<EnvelopeBillRow>

    data class EnvelopeBillRow(
        val id: Long,
        @ColumnInfo(name = "obligationId") val obligationId: Long,
        val name: String,
        @ColumnInfo(name = "amountPaid") val amountPaid: Long,
        @ColumnInfo(name = "isPaid") val isPaid: Boolean
    )

    /** الفواتير المدفوعة المتحوّلة على ظرف، على مدى شهور، بنفس شكل مصروف الظرف. */
    @Query(
        """
        SELECT e.name AS name, SUM(p.amount_paid) AS spent
        FROM MonthOnlinePayment p
        INNER JOIN OnlineObligation o ON o.id = p.obligation_id
        INNER JOIN Month m ON m.id = p.month_id
        INNER JOIN Envelope e ON e.id = o.envelope_id
        WHERE (m.year * 100 + m.month) >= :fromKey AND (m.year * 100 + m.month) <= :toKey
          AND p.is_paid = 1 AND e.deleted_at IS NULL
        GROUP BY o.envelope_id, e.name
        """
    )
    suspend fun getPaidByEnvelopeBetween(
        fromKey: Int,
        toKey: Int
    ): List<MonthEnvelopeDao.EnvelopePeriodSpend>

    /** نفس الحاجة لظرف اتحذف: بيروح لـ«بدون ظرف». */
    @Query(
        """
        SELECT COALESCE(SUM(p.amount_paid), 0)
        FROM MonthOnlinePayment p
        INNER JOIN OnlineObligation o ON o.id = p.obligation_id
        INNER JOIN Month m ON m.id = p.month_id
        INNER JOIN Envelope e ON e.id = o.envelope_id
        WHERE (m.year * 100 + m.month) >= :fromKey AND (m.year * 100 + m.month) <= :toKey
          AND p.is_paid = 1 AND e.deleted_at IS NOT NULL
        """
    )
    suspend fun orphanPaidBillsBetween(fromKey: Int, toKey: Int): Long

    data class EnvelopeChargedTotal(
        @ColumnInfo(name = "envelopeId") val envelopeId: Long,
        @ColumnInfo(name = "total") val total: Long,
        @ColumnInfo(name = "envelopeDeleted") val envelopeDeleted: Int
    )

    /** Sum of what was actually paid online in a month. */
    @Query("SELECT COALESCE(SUM(amount_paid), 0) FROM MonthOnlinePayment WHERE month_id = :monthId AND is_paid = 1")
    suspend fun getTotalPaid(monthId: Long): Long

    /** Sum of everything due online in a month (paid or not). */
    @Query("SELECT COALESCE(SUM(amount_paid), 0) FROM MonthOnlinePayment WHERE month_id = :monthId")
    suspend fun getTotalDue(monthId: Long): Long

    /** The bills of a month that are due on one payment method. */
    @Query(
        """
        SELECT COALESCE(SUM(amount_paid), 0) FROM MonthOnlinePayment
        WHERE month_id = :monthId AND payment_method = :method
        """
    )
    suspend fun getTotalDueByPaymentMethod(monthId: Long, method: String): Long

    @Query("SELECT COUNT(*) FROM MonthOnlinePayment WHERE month_id = :monthId AND is_paid = 1")
    suspend fun countPaid(monthId: Long): Int

    @Query("SELECT COUNT(*) FROM MonthOnlinePayment WHERE month_id = :monthId")
    suspend fun countByMonth(monthId: Long): Int

    /**
     * نفس العدّادين، بس للفواتير اللي بره الأظرف: دي اللي قايمة الأون لاين بترسمها.
     * الفاتورة المتحوّلة على ظرف بقت بند جوه الظرف، فعدّها هنا كان بيطلّع «٦ من ١٠»
     * والقايمة فيها ٨ صفوف.
     */
    @Query(
        "SELECT COUNT(*) FROM MonthOnlinePayment p " +
            "INNER JOIN OnlineObligation o ON o.id = p.obligation_id " +
            "WHERE p.month_id = :monthId AND p.is_paid = 1 AND o.envelope_id IS NULL"
    )
    suspend fun countPaidOutsideEnvelopes(monthId: Long): Int

    /** قسط خلص قبل الشهر ده: صف الشهر بيتشال، لأنه مش استحقاق. */
    @Query("DELETE FROM MonthOnlinePayment WHERE month_id = :monthId AND obligation_id = :obligationId")
    suspend fun deleteForMonth(monthId: Long, obligationId: Long)

    @Query(
        "SELECT COUNT(*) FROM MonthOnlinePayment p " +
            "INNER JOIN OnlineObligation o ON o.id = p.obligation_id " +
            "WHERE p.month_id = :monthId AND o.envelope_id IS NULL"
    )
    suspend fun countOutsideEnvelopes(monthId: Long): Int

    /**
     * كل التزامات الشهر ومعاها ظرفها: دي قايمة «الالتزامات» بعد التوزيع. الفاتورة بقت
     * بند جوه ظرفها، فالشاشة بقت مكان إدارة الالتزام نفسه، والدفع من جوه الظرف.
     */
    @Query(
        "SELECT p.id AS id, p.obligation_id AS obligationId, o.name AS name, " +
            "p.amount_paid AS amountPaid, p.is_paid AS isPaid, e.name AS envelopeName " +
            "FROM MonthOnlinePayment p " +
            "INNER JOIN OnlineObligation o ON o.id = p.obligation_id " +
            "LEFT JOIN Envelope e ON e.id = o.envelope_id " +
            "WHERE p.month_id = :monthId AND o.deleted_at IS NULL " +
            "ORDER BY o.priority DESC, o.name ASC"
    )
    suspend fun getAllWithEnvelopeNames(monthId: Long): List<MonthOnlinePaymentWithEnvelope>

    data class MonthOnlinePaymentWithEnvelope(
        val id: Long,
        @ColumnInfo(name = "obligationId") val obligationId: Long,
        val name: String,
        @ColumnInfo(name = "amountPaid") val amountPaid: Long,
        @ColumnInfo(name = "isPaid") val isPaid: Boolean,
        @ColumnInfo(name = "envelopeName") val envelopeName: String?
    )

    /** كل اللي متحوّل على ظرف في الشهر، مدفوع أو لأ: ده مجموع بنود الظرف المتكررة. */
    @Query(
        "SELECT o.envelope_id AS envelopeId, COALESCE(SUM(p.amount_paid), 0) AS total " +
            "FROM MonthOnlinePayment p " +
            "INNER JOIN OnlineObligation o ON o.id = p.obligation_id " +
            "WHERE p.month_id = :monthId AND o.envelope_id IS NOT NULL " +
            "GROUP BY o.envelope_id"
    )
    suspend fun getChargedTotalsByEnvelope(monthId: Long): List<EnvelopeChargedSum>

    data class EnvelopeChargedSum(
        @ColumnInfo(name = "envelopeId") val envelopeId: Long,
        @ColumnInfo(name = "total") val total: Long
    )

    data class MonthOnlinePaymentWithObligation(
        val id: Long,
        @ColumnInfo(name = "month_id") val monthId: Long,
        @ColumnInfo(name = "obligation_id") val obligationId: Long,
        @ColumnInfo(name = "amount_paid") val amountPaid: Long,
        @ColumnInfo(name = "is_paid") val isPaid: Boolean,
        @ColumnInfo(name = "paid_date") val paidDate: LocalDate?,
        @ColumnInfo(name = "payment_method") val paymentMethod: String? = null,
        @ColumnInfo(name = "created_at") val createdAt: LocalDate,
        @ColumnInfo(name = "updated_at") val updatedAt: LocalDate,
        @ColumnInfo(name = "obligation_name") val obligationName: String,
        @ColumnInfo(name = "obligation_amount") val obligationAmount: Long
    )

    /**
     * The online bills paid this month, in the same shape as every other spend, so
     * المعاملات can list them beside envelope spends and extras and its total can equal
     * the dashboard's المصروف.
     */
    @Query(
        """
        SELECT p.id AS id, o.name AS description, p.amount_paid AS amountPiastres,
               COALESCE(p.paid_date, p.created_at) AS date, e.name AS envelopeName,
               CASE WHEN o.envelope_id IS NULL THEN 1 ELSE 0 END AS isExtra,
               1 AS isOnline, p.payment_method AS paymentMethod
        FROM MonthOnlinePayment p
        INNER JOIN OnlineObligation o ON o.id = p.obligation_id
        LEFT JOIN Envelope e ON e.id = o.envelope_id
        WHERE p.month_id = :monthId AND p.is_paid = 1 AND p.amount_paid > 0
        ORDER BY date DESC, p.id DESC
        """
    )
    suspend fun getActivityForMonth(monthId: Long): List<ActivityRow>

    /** Every online bill paid in any month, newest first. */
    @Query(
        """
        SELECT p.id AS id, o.name AS description, p.amount_paid AS amountPiastres,
               COALESCE(p.paid_date, p.created_at) AS date, e.name AS envelopeName,
               CASE WHEN o.envelope_id IS NULL THEN 1 ELSE 0 END AS isExtra, 1 AS isOnline,
               m.id AS monthId, COALESCE(m.label_month, m.month) AS labelMonth,
               COALESCE(m.label_year, m.year) AS labelYear
        FROM MonthOnlinePayment p
        INNER JOIN OnlineObligation o ON o.id = p.obligation_id
        INNER JOIN Month m ON m.id = p.month_id
        LEFT JOIN Envelope e ON e.id = o.envelope_id
        WHERE p.is_paid = 1 AND p.amount_paid > 0
        ORDER BY date DESC, p.id DESC
        LIMIT :limit
        """
    )
    suspend fun getActivityAll(limit: Int): List<DatedActivityRow>

    /**
     * Every row, including the ones hidden from the screens, for the backup file: a copy
     * that leaves out a deleted row would restore a different app than the one he had.
     */
    @Query("SELECT * FROM MonthOnlinePayment")
    suspend fun getAllForBackup(): List<MonthOnlinePayment>
}
