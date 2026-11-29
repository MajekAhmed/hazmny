package com.majek.hazmny.data.database.dao

import androidx.room.Dao
import androidx.room.Delete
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

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(vararg entries: EnvelopeEntry)

    @Update
    suspend fun update(entry: EnvelopeEntry)

    @Delete
    suspend fun delete(entry: EnvelopeEntry)

    @Query("SELECT * FROM EnvelopeEntry WHERE monthEnvelopeId = :monthEnvelopeId AND deletedAt IS NULL ORDER BY date DESC, createdAt DESC")
    suspend fun getByMonthEnvelope(monthEnvelopeId: Long): List<EnvelopeEntry>

    @Query("SELECT * FROM EnvelopeEntry WHERE id = :id")
    suspend fun getById(id: Long): EnvelopeEntry?

    @Query("""
        SELECT COALESCE(SUM(amount), 0) as total
        FROM EnvelopeEntry
        WHERE monthEnvelopeId = :monthEnvelopeId AND deletedAt IS NULL
    """)
    suspend fun getTotalSpent(monthEnvelopeId: Long): Long

    @Query("UPDATE EnvelopeEntry SET deletedAt = :deletedAt, updatedAt = :updatedAt WHERE id = :id")
    suspend fun softDelete(id: Long, deletedAt: LocalDate, updatedAt: LocalDate)
}