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

    @Query(
        """
        SELECT me.id, me.month_id, me.envelope_id, me.allocated_amount, me.created_at, me.updated_at,
               e.name AS envelope_name, e.sort_order AS envelope_sort_order
        FROM MonthEnvelope me
        JOIN Envelope e ON me.envelope_id = e.id
        WHERE me.month_id = :monthId
        ORDER BY e.sort_order ASC, e.name ASC
        """,
    )
    suspend fun getMonthEnvelopesWithNames(monthId: Long): List<MonthEnvelopeWithEnvelope>

    /**
     * Every envelope of the month with its spent total in one query.
     * Avoids one `SUM` query per envelope (N+1) on the dashboard.
     */
    @Query(
        """
        SELECT me.id, me.month_id, me.envelope_id, me.allocated_amount, me.created_at, me.updated_at,
               e.name AS envelope_name, e.sort_order AS envelope_sort_order, e.is_active AS envelope_is_active,
               COALESCE((
                   SELECT SUM(ee.amount) FROM EnvelopeEntry ee
                   WHERE ee.month_envelope_id = me.id AND ee.deleted_at IS NULL
               ), 0) AS spent_amount
        FROM MonthEnvelope me
        JOIN Envelope e ON me.envelope_id = e.id
        WHERE me.month_id = :monthId
        ORDER BY e.sort_order ASC, e.name ASC
        """,
    )
    suspend fun getMonthEnvelopesWithSpending(monthId: Long): List<MonthEnvelopeWithSpending>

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
        @ColumnInfo(name = "envelope_sort_order") val envelopeSortOrder: Int,
    )

    data class MonthEnvelopeWithSpending(
        val id: Long,
        @ColumnInfo(name = "month_id") val monthId: Long,
        @ColumnInfo(name = "envelope_id") val envelopeId: Long,
        @ColumnInfo(name = "allocated_amount") val allocatedAmount: Long,
        @ColumnInfo(name = "created_at") val createdAt: LocalDate,
        @ColumnInfo(name = "updated_at") val updatedAt: LocalDate,
        @ColumnInfo(name = "envelope_name") val envelopeName: String,
        @ColumnInfo(name = "envelope_sort_order") val envelopeSortOrder: Int,
        @ColumnInfo(name = "envelope_is_active") val envelopeIsActive: Boolean,
        @ColumnInfo(name = "spent_amount") val spentAmount: Long,
    ) {
        /** Allocation - spent. Negative means the envelope is overspent. */
        val remainingAmount: Long get() = allocatedAmount - spentAmount
    }
}
