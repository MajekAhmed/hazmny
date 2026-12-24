package com.majek.hazmny.data.database.dao

import androidx.room.ColumnInfo
import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.majek.hazmny.data.database.entities.MonthEnvelope
import java.time.LocalDate

@Dao
interface MonthEnvelopeDao {

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(monthEnvelope: MonthEnvelope): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(monthEnvelopes: List<MonthEnvelope>)

    @Update
    suspend fun update(monthEnvelope: MonthEnvelope)

    @Query("SELECT * FROM MonthEnvelope WHERE month_id = :monthId ORDER BY id ASC")
    suspend fun getByMonth(monthId: Long): List<MonthEnvelope>

    @Query("SELECT * FROM MonthEnvelope WHERE id = :id")
    suspend fun getById(id: Long): MonthEnvelope?

    @Query("SELECT * FROM MonthEnvelope WHERE month_id = :monthId AND envelope_id = :envelopeId")
    suspend fun getByMonthAndEnvelope(monthId: Long, envelopeId: Long): MonthEnvelope?

    /**
     * The month's envelopes with their template's name and colours.
     *
     * A deleted envelope is not one of them: deleting it removes it from every list that
     * draws envelopes, not only from the envelopes tab. Its month row stays in the file
     * (the history keeps pointing at it), so restoring it from الإعدادات brings the row,
     * its allocation and its spends back exactly as they were.
     */
    @Query(
        """
        SELECT me.id, me.month_id, me.envelope_id, me.allocated_amount, me.created_at, me.updated_at,
               e.name AS envelope_name, e.sort_order AS envelope_sort_order,
               e.deleted_at AS envelope_deleted_at,
               e.icon AS envelope_icon, e.color AS envelope_color
        FROM MonthEnvelope me
        JOIN Envelope e ON me.envelope_id = e.id
        WHERE me.month_id = :monthId AND e.deleted_at IS NULL
        ORDER BY e.sort_order ASC, e.name ASC
        """
    )
    suspend fun getMonthEnvelopesWithNames(monthId: Long): List<MonthEnvelopeWithEnvelope>

    @Query("UPDATE MonthEnvelope SET allocated_amount = :allocatedAmount, updated_at = :updatedAt WHERE id = :id")
    suspend fun updateAllocatedAmount(id: Long, allocatedAmount: Long, updatedAt: LocalDate)

    @Query("SELECT COALESCE(SUM(allocated_amount), 0) FROM MonthEnvelope WHERE month_id = :monthId")
    suspend fun getTotalAllocated(monthId: Long): Long

    data class MonthEnvelopeWithEnvelope(
        val id: Long,
        @ColumnInfo(name = "month_id") val monthId: Long,
        @ColumnInfo(name = "envelope_id") val envelopeId: Long,
        @ColumnInfo(name = "allocated_amount") val allocatedAmount: Long,
        @ColumnInfo(name = "created_at") val createdAt: LocalDate,
        @ColumnInfo(name = "updated_at") val updatedAt: LocalDate,
        @ColumnInfo(name = "envelope_name") val envelopeName: String,
        @ColumnInfo(name = "envelope_deleted_at") val envelopeDeletedAt: java.time.LocalDate?,
        @ColumnInfo(name = "envelope_icon") val envelopeIcon: String?,
        @ColumnInfo(name = "envelope_color") val envelopeColor: String?,
        @ColumnInfo(name = "envelope_sort_order") val envelopeSortOrder: Int
    )

    /**
     * Spending per envelope across a run of months, keyed by the month's year-month
     * number (year * 100 + month) so one query covers "the last three months" without
     * a query per month. A deleted envelope is left out, the same rule the month's own
     * envelope list follows.
     */
    @Query(
        """
        SELECT e.name AS name, SUM(ee.amount) AS spent
        FROM EnvelopeEntry ee
        JOIN MonthEnvelope me ON me.id = ee.month_envelope_id
        JOIN Month m ON m.id = me.month_id
        JOIN Envelope e ON e.id = me.envelope_id
        WHERE (m.year * 100 + m.month) >= :fromKey AND (m.year * 100 + m.month) <= :toKey
          AND ee.is_adjustment = 0 AND e.deleted_at IS NULL
        GROUP BY me.envelope_id, e.name
        ORDER BY spent DESC
        """
    )
    suspend fun getSpentByEnvelopeBetween(fromKey: Int, toKey: Int): List<EnvelopePeriodSpend>

    /**
     * Spending that belongs to an envelope he deleted: it still counts in المنصرف, under
     * «بدون ظرف», so the totals keep adding up to what is in the ledger while no screen
     * draws the deleted envelope again.
     */
    @Query(
        """
        SELECT COALESCE(SUM(ee.amount), 0)
        FROM EnvelopeEntry ee
        JOIN MonthEnvelope me ON me.id = ee.month_envelope_id
        JOIN Envelope e ON e.id = me.envelope_id
        WHERE me.month_id = :monthId AND ee.deleted_at IS NULL AND ee.is_adjustment = 0
          AND e.deleted_at IS NOT NULL
        """
    )
    suspend fun orphanEnvelopeSpend(monthId: Long): Long

    /** The same orphan spending over a run of months, for الدونات وتقرير السنة. */
    @Query(
        """
        SELECT COALESCE(SUM(ee.amount), 0)
        FROM EnvelopeEntry ee
        JOIN MonthEnvelope me ON me.id = ee.month_envelope_id
        JOIN Envelope e ON e.id = me.envelope_id
        JOIN Month m ON m.id = me.month_id
        WHERE (m.year * 100 + m.month) >= :fromKey AND (m.year * 100 + m.month) <= :toKey
          AND ee.deleted_at IS NULL AND ee.is_adjustment = 0 AND e.deleted_at IS NOT NULL
        """
    )
    suspend fun orphanEnvelopeSpendBetween(fromKey: Int, toKey: Int): Long

    /** One envelope's total spend over a period, for the dashboard's ring. */
    data class EnvelopePeriodSpend(
        val name: String,
        val spent: Long
    )

    /**
     * Every row, including the ones hidden from the screens, for the backup file: a copy
     * that leaves out a deleted row would restore a different app than the one he had.
     */
    @Query("SELECT * FROM MonthEnvelope")
    suspend fun getAllForBackup(): List<MonthEnvelope>
}
