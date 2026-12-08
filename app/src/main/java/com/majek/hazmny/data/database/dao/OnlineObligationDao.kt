package com.majek.hazmny.data.database.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.majek.hazmny.data.database.entities.OnlineObligation
import kotlinx.coroutines.flow.Flow
import java.time.LocalDate

@Dao
interface OnlineObligationDao {

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(obligation: OnlineObligation): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(vararg obligations: OnlineObligation)

    @Update
    suspend fun update(obligation: OnlineObligation)

    @Query("SELECT * FROM OnlineObligation WHERE deleted_at IS NULL AND is_active = 1 ORDER BY priority DESC, name ASC")
    suspend fun getActive(): List<OnlineObligation>

    @Query("SELECT * FROM OnlineObligation WHERE deleted_at IS NULL AND is_active = 1 ORDER BY priority DESC, name ASC")
    fun observeActive(): Flow<List<OnlineObligation>>

    @Query("SELECT * FROM OnlineObligation WHERE deleted_at IS NULL ORDER BY name ASC")
    suspend fun getAll(): List<OnlineObligation>

    @Query("SELECT * FROM OnlineObligation WHERE id = :id")
    suspend fun getById(id: Long): OnlineObligation?

    @Query("SELECT COUNT(*) FROM OnlineObligation WHERE deleted_at IS NULL")
    suspend fun count(): Int

    @Query("UPDATE OnlineObligation SET deleted_at = :deletedAt, updated_at = :updatedAt WHERE id = :id")
    suspend fun softDelete(id: Long, deletedAt: LocalDate, updatedAt: LocalDate)

    /** Puts a row back exactly as it was: the undo behind a delete. */
    @Query("UPDATE OnlineObligation SET deleted_at = NULL, updated_at = :updatedAt WHERE id = :id")
    suspend fun restore(id: Long, updatedAt: LocalDate)

    /**
     * Every row, including the ones hidden from the screens, for the backup file: a copy
     * that leaves out a deleted row would restore a different app than the one he had.
     */
    @Query("SELECT * FROM OnlineObligation")
    suspend fun getAllForBackup(): List<OnlineObligation>
}
