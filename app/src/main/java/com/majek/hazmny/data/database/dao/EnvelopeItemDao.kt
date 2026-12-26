package com.majek.hazmny.data.database.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.majek.hazmny.data.database.entities.EnvelopeItem
import kotlinx.coroutines.flow.Flow
import java.time.LocalDate

@Dao
interface EnvelopeItemDao {

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(item: EnvelopeItem): Long

    @Update
    suspend fun update(item: EnvelopeItem)

    @Query(
        "SELECT * FROM EnvelopeItem WHERE month_envelope_id = :monthEnvelopeId AND deleted_at IS NULL " +
            "ORDER BY sort_order ASC, id ASC"
    )
    suspend fun getByMonthEnvelope(monthEnvelopeId: Long): List<EnvelopeItem>

    @Query(
        "SELECT * FROM EnvelopeItem WHERE month_envelope_id = :monthEnvelopeId AND deleted_at IS NULL " +
            "ORDER BY sort_order ASC, id ASC"
    )
    fun observeByMonthEnvelope(monthEnvelopeId: Long): Flow<List<EnvelopeItem>>

    @Query("SELECT * FROM EnvelopeItem WHERE id = :id")
    suspend fun getById(id: Long): EnvelopeItem?

    @Query("SELECT COALESCE(SUM(amount), 0) FROM EnvelopeItem WHERE month_envelope_id = :monthEnvelopeId AND deleted_at IS NULL")
    suspend fun getTotal(monthEnvelopeId: Long): Long

    @Query(
        "SELECT COALESCE(SUM(amount), 0) FROM EnvelopeItem WHERE month_envelope_id = :monthEnvelopeId " +
            "AND deleted_at IS NULL AND is_paid = 1"
    )
    suspend fun getTotalPaid(monthEnvelopeId: Long): Long

    @Query("UPDATE EnvelopeItem SET is_paid = :paid, paid_date = :paidDate, updated_at = :updatedAt WHERE id = :id")
    suspend fun setPaid(id: Long, paid: Boolean, paidDate: LocalDate?, updatedAt: LocalDate)

    @Query("UPDATE EnvelopeItem SET deleted_at = :deletedAt, updated_at = :updatedAt WHERE id = :id")
    suspend fun softDelete(id: Long, deletedAt: LocalDate, updatedAt: LocalDate)

    /** Puts a row back exactly as it was: the undo behind a delete. */
    @Query("UPDATE EnvelopeItem SET deleted_at = NULL, updated_at = :updatedAt WHERE id = :id")
    suspend fun restore(id: Long, updatedAt: LocalDate)

    @Query("UPDATE EnvelopeItem SET sort_order = :sortOrder, updated_at = :updatedAt WHERE id = :id")
    suspend fun updateSortOrder(id: Long, sortOrder: Int, updatedAt: LocalDate)

    /** Totals for every envelope of one month, so a list costs one query. */
    @Query(
        "SELECT i.month_envelope_id AS monthEnvelopeId, COALESCE(SUM(i.amount), 0) AS total " +
            "FROM EnvelopeItem i JOIN MonthEnvelope me ON me.id = i.month_envelope_id " +
            "WHERE me.month_id = :monthId AND i.deleted_at IS NULL GROUP BY i.month_envelope_id"
    )
    suspend fun getTotalsByMonth(monthId: Long): List<EnvelopeItemTotal>

    /**
     * What each envelope of one month has actually paid: the بنود marked مسدد.
     *
     * A paid بند is money that left, so it counts in المنصرف and drops المتبقي, exactly like
     * an expense row. Unpaying it takes the amount back out. It is one source, not two: the
     * mark writes no EnvelopeEntry, so nothing is counted twice.
     */
    @Query(
        "SELECT i.month_envelope_id AS monthEnvelopeId, COALESCE(SUM(i.amount), 0) AS total " +
            "FROM EnvelopeItem i JOIN MonthEnvelope me ON me.id = i.month_envelope_id " +
            "WHERE me.month_id = :monthId AND i.deleted_at IS NULL AND i.is_paid = 1 " +
            "AND (i.paid_date IS NULL OR i.paid_date <= :today) " +
            "GROUP BY i.month_envelope_id"
    )
    suspend fun getPaidTotalsByMonth(monthId: Long, today: java.time.LocalDate): List<EnvelopeItemTotal>

    /** The same paid totals keyed by the envelope template, for الترحيل والمقارنة. */
    @Query(
        "SELECT me.envelope_id AS envelopeId, COALESCE(SUM(i.amount), 0) AS spent " +
            "FROM EnvelopeItem i JOIN MonthEnvelope me ON me.id = i.month_envelope_id " +
            "WHERE me.month_id = :monthId AND i.deleted_at IS NULL AND i.is_paid = 1 " +
            "GROUP BY me.envelope_id"
    )
    suspend fun getPaidByEnvelope(monthId: Long): List<EnvelopeSpendRow>

    /**
     * Paid بنود per envelope across a run of months, the same window the expense rows are
     * summed over, so the ring and تقرير السنة show the same spending the month shows.
     */
    @Query(
        """
        SELECT e.name AS name, SUM(i.amount) AS spent
        FROM EnvelopeItem i
        JOIN MonthEnvelope me ON me.id = i.month_envelope_id
        JOIN Month m ON m.id = me.month_id
        JOIN Envelope e ON e.id = me.envelope_id
        WHERE (m.year * 100 + m.month) >= :fromKey AND (m.year * 100 + m.month) <= :toKey
          AND i.deleted_at IS NULL AND i.is_paid = 1 AND e.deleted_at IS NULL
        GROUP BY me.envelope_id, e.name
        """
    )
    suspend fun getPaidByEnvelopeBetween(
        fromKey: Int,
        toKey: Int
    ): List<MonthEnvelopeDao.EnvelopePeriodSpend>

    /** بنود «مسدد» جوّه ظرف محذوف: مصروف برضه، بيتحسب تحت «بدون ظرف». */
    @Query(
        "SELECT COALESCE(SUM(i.amount), 0) FROM EnvelopeItem i " +
            "JOIN MonthEnvelope me ON me.id = i.month_envelope_id " +
            "JOIN Envelope e ON e.id = me.envelope_id " +
            "WHERE me.month_id = :monthId AND i.deleted_at IS NULL AND i.is_paid = 1 " +
            "AND e.deleted_at IS NOT NULL"
    )
    suspend fun orphanPaidItems(monthId: Long): Long

    @Query(
        "SELECT COALESCE(SUM(i.amount), 0) FROM EnvelopeItem i " +
            "JOIN MonthEnvelope me ON me.id = i.month_envelope_id " +
            "JOIN Envelope e ON e.id = me.envelope_id " +
            "JOIN Month m ON m.id = me.month_id " +
            "WHERE (m.year * 100 + m.month) >= :fromKey AND (m.year * 100 + m.month) <= :toKey " +
            "AND i.deleted_at IS NULL AND i.is_paid = 1 AND e.deleted_at IS NOT NULL"
    )
    suspend fun orphanPaidItemsBetween(fromKey: Int, toKey: Int): Long

    /** How many بنود this envelope has in any month, for the switch's guard. */
    @Query(
        "SELECT COUNT(*) FROM EnvelopeItem i " +
            "JOIN MonthEnvelope me ON me.id = i.month_envelope_id " +
            "WHERE me.envelope_id = :templateId AND i.deleted_at IS NULL"
    )
    suspend fun countForTemplate(templateId: Long): Int

    /**
     * Every row, including the ones hidden from the screens, for the backup file: a copy
     * that leaves out a deleted row would restore a different app than the one he had.
     */
    @Query("SELECT * FROM EnvelopeItem")
    suspend fun getAllForBackup(): List<EnvelopeItem>
}

/** One row of [EnvelopeItemDao.getTotalsByMonth]. */
data class EnvelopeItemTotal(
    val monthEnvelopeId: Long,
    val total: Long
)
