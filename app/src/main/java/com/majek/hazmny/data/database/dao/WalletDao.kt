package com.majek.hazmny.data.database.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.majek.hazmny.data.database.entities.WalletOpening
import com.majek.hazmny.data.database.entities.WalletTransfer
import java.time.LocalDate

/** حركة واحدة في محفظة: الوصف والمبلغ والتاريخ، لسطر «آخر حركة». */
data class WalletMovementRow(
    val wallet: String,
    val description: String,
    val amount: Long,
    val date: LocalDate
)

/** صف مجموع لحركة من محفظة واحدة. */
data class WalletFlowRow(
    val wallet: String,
    val total: Long
)

@Dao
interface WalletDao {

    // ---------------------------------------------------------------- opening balances

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun saveOpening(row: WalletOpening)

    @Query("DELETE FROM WalletOpening")
    suspend fun clearOpenings()

    @Query("SELECT * FROM WalletOpening")
    suspend fun openings(): List<WalletOpening>

    // ---------------------------------------------------------------- transfers

    @Insert
    suspend fun insertTransfer(row: WalletTransfer): Long

    @Query(
        """
        SELECT from_wallet AS wallet, COALESCE(SUM(amount), 0) AS total FROM WalletTransfer
        WHERE deleted_at IS NULL AND date > :after
        GROUP BY from_wallet
        """
    )
    suspend fun transfersOutAfter(after: LocalDate): List<WalletFlowRow>

    @Query(
        """
        SELECT to_wallet AS wallet, COALESCE(SUM(amount), 0) AS total FROM WalletTransfer
        WHERE deleted_at IS NULL AND date > :after
        GROUP BY to_wallet
        """
    )
    suspend fun transfersInAfter(after: LocalDate): List<WalletFlowRow>

    @Query(
        """
        SELECT * FROM WalletTransfer WHERE deleted_at IS NULL ORDER BY date DESC, id DESC
        """
    )
    suspend fun allTransfers(): List<WalletTransfer>

    // ---------------------------------------------------------------- money going out

    /** مصاريف الأظرف اللي اتدفعت من محفظة، من بعد تاريخ السريان. التسويات مش مصروف. */
    @Query(
        """
        SELECT e.payment_method AS wallet, COALESCE(SUM(e.amount), 0) AS total
        FROM EnvelopeEntry e
        WHERE e.deleted_at IS NULL AND e.is_adjustment = 0
          AND e.payment_method IS NOT NULL AND e.date > :after
        GROUP BY e.payment_method
        """
    )
    suspend fun envelopeSpendAfter(after: LocalDate): List<WalletFlowRow>

    /** المصاريف الإضافية اللي اتدفعت من محفظة. */
    @Query(
        """
        SELECT payment_method AS wallet, COALESCE(SUM(amount), 0) AS total
        FROM ExtraExpense
        WHERE deleted_at IS NULL AND payment_method IS NOT NULL AND date > :after
        GROUP BY payment_method
        """
    )
    suspend fun extraSpendAfter(after: LocalDate): List<WalletFlowRow>

    /** بنود اتعلّمت مسدد من محفظة: مسدد = فلوس خرجت، زي أي مصروف. */
    @Query(
        """
        SELECT i.payment_method AS wallet, COALESCE(SUM(i.amount), 0) AS total
        FROM EnvelopeItem i JOIN MonthEnvelope me ON me.id = i.month_envelope_id
        WHERE i.deleted_at IS NULL AND i.is_paid = 1 AND i.paid_date IS NOT NULL
          AND i.payment_method IS NOT NULL AND i.paid_date > :after
        GROUP BY i.payment_method
        """
    )
    suspend fun paidItemsAfter(after: LocalDate): List<WalletFlowRow>

    /** الفواتير اللي اتسددت من محفظة. */
    @Query(
        """
        SELECT payment_method AS wallet, COALESCE(SUM(amount_paid), 0) AS total
        FROM MonthOnlinePayment
        WHERE is_paid = 1 AND payment_method IS NOT NULL AND paid_date IS NOT NULL
          AND paid_date > :afterMillis
        GROUP BY payment_method
        """
    )
    suspend fun billsPaidAfter(afterMillis: Long): List<WalletFlowRow>

    // ---------------------------------------------------------------- last movement

    /**
     * آخر حركة في كل محفظة: اللي بتتعرض تحت اسم المحفظة في شاشة المحافظ. الصفوف بتيجي
     * مرتبة بالأحدث، والكود بياخد أول صف لكل محفظة — مفيش داعي لاستعلام لكل محفظة.
     */
    @Query(
        """
        SELECT payment_method AS wallet, description AS description, amount AS amount, date AS date
        FROM EnvelopeEntry
        WHERE deleted_at IS NULL AND is_adjustment = 0 AND payment_method IS NOT NULL AND date > :after
        ORDER BY date DESC, id DESC
        """
    )
    suspend fun lastEnvelopeMovementsAfter(after: LocalDate): List<WalletMovementRow>

    @Query(
        """
        SELECT payment_method AS wallet, description AS description, amount AS amount, date AS date
        FROM ExtraExpense
        WHERE deleted_at IS NULL AND payment_method IS NOT NULL AND date > :after
        ORDER BY date DESC, id DESC
        """
    )
    suspend fun lastExtraMovementsAfter(after: LocalDate): List<WalletMovementRow>

    @Query(
        """
        SELECT from_wallet AS wallet, COALESCE(note, '') AS description, amount AS amount, date AS date
        FROM WalletTransfer
        WHERE deleted_at IS NULL AND date > :after
        ORDER BY date DESC, id DESC
        """
    )
    suspend fun lastTransfersAfter(after: LocalDate): List<WalletMovementRow>

    // ---------------------------------------------------------------- money coming in

    /** المرتبات اللي بدأت بعد تاريخ السريان، بتروح البنك. */
    @Query("SELECT * FROM Month")
    suspend fun allMonths(): List<com.majek.hazmny.data.database.entities.Month>

    /**
     * الحركات اللي مالها طريقة دفع: بتفضل في السجل والظرف، ومابتدخلش أي رصيد محفظة.
     * الرقم ده بيتعرض على شاشة المحافظ عشان الإجمالي يفضل صادق.
     */
    @Query(
        """
        SELECT COUNT(*) FROM EnvelopeEntry
        WHERE deleted_at IS NULL AND is_adjustment = 0 AND payment_method IS NULL AND date > :after
        """
    )
    suspend fun unspecifiedEnvelopeCountAfter(after: LocalDate): Int

    @Query(
        """
        SELECT COALESCE(SUM(amount), 0) FROM EnvelopeEntry
        WHERE deleted_at IS NULL AND is_adjustment = 0 AND payment_method IS NULL AND date > :after
        """
    )
    suspend fun unspecifiedEnvelopeTotalAfter(after: LocalDate): Long

    @Query(
        """
        SELECT COALESCE(SUM(amount), 0) FROM ExtraExpense
        WHERE deleted_at IS NULL AND payment_method IS NULL AND date > :after
        """
    )
    suspend fun unspecifiedExtraTotalAfter(after: LocalDate): Long

    @Query(
        """
        SELECT COUNT(*) FROM EnvelopeItem
        WHERE deleted_at IS NULL AND is_paid = 1 AND paid_date IS NOT NULL
          AND payment_method IS NULL AND paid_date > :after
        """
    )
    suspend fun unspecifiedPaidItemsCountAfter(after: LocalDate): Int

    @Query(
        """
        SELECT COALESCE(SUM(amount), 0) FROM EnvelopeItem
        WHERE deleted_at IS NULL AND is_paid = 1 AND paid_date IS NOT NULL
          AND payment_method IS NULL AND paid_date > :after
        """
    )
    suspend fun unspecifiedPaidItemsTotalAfter(after: LocalDate): Long
}
