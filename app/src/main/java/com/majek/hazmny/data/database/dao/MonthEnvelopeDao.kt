package com.majek.hazmny.data.database.dao

import androidx.room.Dao
import androidx.room.Delete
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
    suspend fun insertAll(vararg monthEnvelopes: MonthEnvelope)

    @Update
    suspend fun update(monthEnvelope: MonthEnvelope)

    @Delete
    suspend fun delete(monthEnvelope: MonthEnvelope)

    @Query("SELECT * FROM MonthEnvelope WHERE monthId = :monthId ORDER BY id ASC")
    suspend fun getByMonth(monthId: Long): List<MonthEnvelope>

    @Query("SELECT * FROM MonthEnvelope WHERE monthId = :monthId AND envelopeId = :envelopeId")
    suspend fun getByMonthAndEnvelope(monthId: Long, envelopeId: Long): MonthEnvelope?

    @Query("""
        SELECT me.*, e.name as envelopeName, e.sortOrder as envelopeSortOrder
        FROM MonthEnvelope me
        JOIN Envelope e ON me.envelopeId = e.id
        WHERE me.monthId = :monthId
        ORDER BY e.sortOrder ASC, e.name ASC
    """)
    suspend fun getMonthEnvelopesWithNames(monthId: Long): List<MonthEnvelopeWithEnvelope>

    @Query("UPDATE MonthEnvelope SET allocatedAmount = :allocatedAmount, updatedAt = :updatedAt WHERE id = :id")
    suspend fun updateAllocatedAmount(id: Long, allocatedAmount: Long, updatedAt: LocalDate)

    data class MonthEnvelopeWithEnvelope(
        val id: Long,
        val monthId: Long,
        val envelopeId: Long,
        val allocatedAmount: Long,
        val createdAt: LocalDate,
        val updatedAt: LocalDate,
        val envelopeName: String,
        val envelopeSortOrder: Int
    )
}