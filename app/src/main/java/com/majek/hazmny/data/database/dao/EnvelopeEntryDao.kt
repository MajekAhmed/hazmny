package com.majek.hazmny.data.database.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.majek.hazmny.data.database.entities.EnvelopeEntry
import java.time.LocalDate

@Dao
interface EnvelopeEntryDao {

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(entry: EnvelopeEntry): Long

    @Update
    suspend fun update(entry: EnvelopeEntry)

    @Query(
        """
        SELECT * FROM EnvelopeEntry
        WHERE month_envelope_id = :monthEnvelopeId AND deleted_at IS NULL
        ORDER BY date DESC, created_at DESC
        """
    )
    suspend fun getByMonthEnvelope(monthEnvelopeId: Long): List<EnvelopeEntry>

    /** Every spend in the month, across all its envelopes, newest first. */
    @Query(
        """
        SELECT e.id AS id, e.description AS description, e.amount AS amountPiastres,
               e.date AS date, env.name AS envelopeName, 0 AS isExtra, 0 AS isOnline,
               e.payment_method AS paymentMethod
        FROM EnvelopeEntry e
        INNER JOIN MonthEnvelope me ON me.id = e.month_envelope_id
        INNER JOIN Envelope env ON env.id = me.envelope_id
        WHERE me.month_id = :monthId AND e.deleted_at IS NULL
        ORDER BY e.date DESC, e.id DESC
        """
    )
    suspend fun getActivityForMonth(monthId: Long): List<ActivityRow>

    /** Every spend in every month, newest first: البحث runs over the whole history. */
    @Query(
        """
        SELECT e.id AS id, e.description AS description, e.amount AS amountPiastres,
               e.date AS date, env.name AS envelopeName, 0 AS isExtra, 0 AS isOnline,
               m.id AS monthId, COALESCE(m.label_month, m.month) AS labelMonth,
               COALESCE(m.label_year, m.year) AS labelYear
        FROM EnvelopeEntry e
        INNER JOIN MonthEnvelope me ON me.id = e.month_envelope_id
        INNER JOIN Envelope env ON env.id = me.envelope_id
        INNER JOIN Month m ON m.id = me.month_id
        WHERE e.deleted_at IS NULL
        ORDER BY e.date DESC, e.id DESC
        LIMIT :limit
        """
    )
    suspend fun getActivityAll(limit: Int): List<DatedActivityRow>

    /**
     * What every envelope of one month spent, in one query. The month setup needs this for
     * ترحيل الفايض, and asking per envelope would run a query per row while the screen opens.
     */
    @Query(
        """
        SELECT me.envelope_id AS envelopeId,
               COALESCE(SUM(CASE WHEN e.is_adjustment = 0 THEN e.amount ELSE 0 END), 0) AS spent
        FROM MonthEnvelope me
        LEFT JOIN EnvelopeEntry e
            ON e.month_envelope_id = me.id AND e.deleted_at IS NULL
        WHERE me.month_id = :monthId
        GROUP BY me.envelope_id
        """
    )
    suspend fun getSpentByEnvelope(monthId: Long): List<EnvelopeSpendRow>

    /**
     * What تسوية moved in every envelope of one month, in one query. The carry needs it next
     * to the spending: the remaining he sees is allocation minus both.
     */
    @Query(
        """
        SELECT me.envelope_id AS envelopeId,
               COALESCE(SUM(CASE WHEN e.is_adjustment = 1 THEN e.amount ELSE 0 END), 0) AS spent
        FROM MonthEnvelope me
        LEFT JOIN EnvelopeEntry e
            ON e.month_envelope_id = me.id AND e.deleted_at IS NULL
        WHERE me.month_id = :monthId
        GROUP BY me.envelope_id
        """
    )
    suspend fun getAdjustmentsByEnvelope(monthId: Long): List<EnvelopeSpendRow>

    @Query("SELECT * FROM EnvelopeEntry WHERE id = :id")
    suspend fun getById(id: Long): EnvelopeEntry?

    /**
     * What the envelope actually bought: تسوية rows are left out on purpose. A correction is
     * not a purchase, so it must never inflate المنصرف, the ring, or a month comparison.
     */
    @Query(
        """
        SELECT COALESCE(SUM(amount), 0) FROM EnvelopeEntry
        WHERE month_envelope_id = :monthEnvelopeId AND deleted_at IS NULL
          AND is_adjustment = 0 AND date <= :today
        """
    )
    suspend fun getTotalSpent(monthEnvelopeId: Long, today: java.time.LocalDate): Long

    /** What تسوية moved in this envelope: positive took money out, negative put it back. */
    @Query(
        """
        SELECT COALESCE(SUM(amount), 0) FROM EnvelopeEntry
        WHERE month_envelope_id = :monthEnvelopeId AND deleted_at IS NULL
          AND is_adjustment = 1
        """
    )
    suspend fun getTotalAdjustments(monthEnvelopeId: Long): Long

    /** What went from one payment method inside the envelopes of a month. */
    @Query(
        """
        SELECT COALESCE(SUM(e.amount), 0) FROM EnvelopeEntry e
        JOIN MonthEnvelope me ON e.month_envelope_id = me.id
        WHERE me.month_id = :monthId AND e.deleted_at IS NULL AND e.payment_method = :method
        """
    )
    suspend fun getTotalByPaymentMethod(monthId: Long, method: String): Long

    @Query("UPDATE EnvelopeEntry SET deleted_at = :deletedAt, updated_at = :updatedAt WHERE id = :id")
    suspend fun softDelete(id: Long, deletedAt: LocalDate, updatedAt: LocalDate)

    /** Puts a row back exactly as it was: the undo behind a delete. */
    @Query("UPDATE EnvelopeEntry SET deleted_at = NULL, updated_at = :updatedAt WHERE id = :id")
    suspend fun restore(id: Long, updatedAt: LocalDate)

    /**
     * Every row, including the ones hidden from the screens, for the backup file: a copy
     * that leaves out a deleted row would restore a different app than the one he had.
     */
    @Query("SELECT * FROM EnvelopeEntry")
    suspend fun getAllForBackup(): List<EnvelopeEntry>
}
