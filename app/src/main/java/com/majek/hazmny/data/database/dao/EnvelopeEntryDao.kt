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
        """,
    )
    suspend fun getByMonthEnvelope(monthEnvelopeId: Long): List<EnvelopeEntry>

    @Query("SELECT * FROM EnvelopeEntry WHERE id = :id")
    suspend fun getById(id: Long): EnvelopeEntry?

    @Query(
        """
        SELECT COALESCE(SUM(amount), 0) FROM EnvelopeEntry
        WHERE month_envelope_id = :monthEnvelopeId AND deleted_at IS NULL
        """,
    )
    suspend fun getTotalSpent(monthEnvelopeId: Long): Long

    @Query("UPDATE EnvelopeEntry SET deleted_at = :deletedAt, updated_at = :updatedAt WHERE id = :id")
    suspend fun softDelete(id: Long, deletedAt: LocalDate, updatedAt: LocalDate)
}
