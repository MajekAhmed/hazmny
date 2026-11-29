package com.majek.hazmny.data.database.dao

import androidx.room.Dao
import androidx.room.Delete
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

    @Delete
    suspend fun delete(obligation: OnlineObligation)

    @Query("SELECT * FROM OnlineObligation WHERE deletedAt IS NULL AND isActive = 1 ORDER BY priority DESC, name ASC")
    suspend fun getActive(): List<OnlineObligation>

    @Query("SELECT * FROM OnlineObligation WHERE deletedAt IS NULL AND isActive = 1 ORDER BY priority DESC, name ASC")
    fun observeActive(): Flow<List<OnlineObligation>>

    @Query("SELECT * FROM OnlineObligation WHERE deletedAt IS NULL ORDER BY name ASC")
    suspend fun getAll(): List<OnlineObligation>

    @Query("SELECT * FROM OnlineObligation WHERE id = :id")
    suspend fun getById(id: Long): OnlineObligation?

    @Query("UPDATE OnlineObligation SET deletedAt = :deletedAt, updatedAt = :updatedAt WHERE id = :id")
    suspend fun softDelete(id: Long, deletedAt: LocalDate, updatedAt: LocalDate)
}