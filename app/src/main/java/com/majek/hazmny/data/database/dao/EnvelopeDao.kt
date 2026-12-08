package com.majek.hazmny.data.database.dao

import androidx.room.Dao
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

    @Query("SELECT * FROM Envelope WHERE deleted_at IS NULL AND is_active = 1 ORDER BY sort_order ASC, name ASC")
    suspend fun getActive(): List<Envelope>

    @Query("SELECT * FROM Envelope WHERE deleted_at IS NULL AND is_active = 1 ORDER BY sort_order ASC, name ASC")
    fun observeActive(): Flow<List<Envelope>>

    @Query("SELECT * FROM Envelope WHERE deleted_at IS NULL ORDER BY sort_order ASC, name ASC")
    suspend fun getAll(): List<Envelope>

    @Query("SELECT * FROM Envelope WHERE id = :id")
    suspend fun getById(id: Long): Envelope?

    /** Every template, deleted ones included, so settings can offer a restore. */
    @Query("SELECT * FROM Envelope ORDER BY sort_order ASC, name ASC")
    suspend fun getAllIncludingDeleted(): List<Envelope>

    @Query("UPDATE Envelope SET deleted_at = NULL, updated_at = :updatedAt WHERE id = :id")
    suspend fun restore(id: Long, updatedAt: LocalDate)

    @Query("SELECT COUNT(*) FROM Envelope WHERE deleted_at IS NULL")
    suspend fun count(): Int

    @Query("UPDATE Envelope SET deleted_at = :deletedAt, updated_at = :updatedAt WHERE id = :id")
    suspend fun softDelete(id: Long, deletedAt: LocalDate, updatedAt: LocalDate)

    @Query("UPDATE Envelope SET sort_order = :sortOrder, updated_at = :updatedAt WHERE id = :id")
    suspend fun updateSortOrder(id: Long, sortOrder: Int, updatedAt: LocalDate)

    /** Switches the envelope between fixed بنود and variable spends. */
    @Query("UPDATE Envelope SET kind = :kind, updated_at = :updatedAt WHERE id = :id")
    suspend fun setKind(id: Long, kind: String, updatedAt: LocalDate)

    /**
     * Every row, including the ones hidden from the screens, for the backup file: a copy
     * that leaves out a deleted row would restore a different app than the one he had.
     */
    @Query("SELECT * FROM Envelope")
    suspend fun getAllForBackup(): List<Envelope>
}
