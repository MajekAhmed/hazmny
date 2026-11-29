package com.majek.hazmny.data.database.dao

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.majek.hazmny.data.database.entities.Envelope
import kotlinx.coroutines.flow.Flow
import java.time.LocalDate

@Dao
interface EnvelopeDao {

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(envelope: Envelope): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(vararg envelopes: Envelope)

    @Update
    suspend fun update(envelope: Envelope)

    @Delete
    suspend fun delete(envelope: Envelope)

    @Query("SELECT * FROM Envelope WHERE deletedAt IS NULL AND isActive = 1 ORDER BY sortOrder ASC, name ASC")
    suspend fun getActive(): List<Envelope>

    @Query("SELECT * FROM Envelope WHERE deletedAt IS NULL AND isActive = 1 ORDER BY sortOrder ASC, name ASC")
    fun observeActive(): Flow<List<Envelope>>

    @Query("SELECT * FROM Envelope WHERE deletedAt IS NULL ORDER BY sortOrder ASC, name ASC")
    suspend fun getAll(): List<Envelope>

    @Query("SELECT * FROM Envelope WHERE id = :id")
    suspend fun getById(id: Long): Envelope?

    @Query("UPDATE Envelope SET deletedAt = :deletedAt, updatedAt = :updatedAt WHERE id = :id")
    suspend fun softDelete(id: Long, deletedAt: LocalDate, updatedAt: LocalDate)
}