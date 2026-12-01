package com.majek.hazmny.data.database.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.majek.hazmny.data.database.entities.FixedObligation
import com.majek.hazmny.data.database.entities.PaymentMethod
import kotlinx.coroutines.flow.Flow
import java.time.LocalDate

/**
 * DAO for fixed monthly obligations. The SQL table is still `OnlineObligation`
 * (legacy name, see [FixedObligation]).
 */
@Dao
interface FixedObligationDao {

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(obligation: FixedObligation): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(vararg obligations: FixedObligation)

    @Update
    suspend fun update(obligation: FixedObligation)

    @Query("SELECT * FROM OnlineObligation WHERE deleted_at IS NULL AND is_active = 1 ORDER BY priority DESC, name ASC")
    suspend fun getActive(): List<FixedObligation>

    @Query(
        """
        SELECT * FROM OnlineObligation
        WHERE deleted_at IS NULL AND is_active = 1 AND payment_method = :method
        ORDER BY priority DESC, name ASC
        """,
    )
    suspend fun getActiveByMethod(method: PaymentMethod): List<FixedObligation>

    @Query("SELECT * FROM OnlineObligation WHERE deleted_at IS NULL AND is_active = 1 ORDER BY priority DESC, name ASC")
    fun observeActive(): Flow<List<FixedObligation>>

    @Query(
        """
        SELECT * FROM OnlineObligation
        WHERE deleted_at IS NULL AND is_active = 1 AND payment_method = :method
        ORDER BY priority DESC, name ASC
        """,
    )
    fun observeActiveByMethod(method: PaymentMethod): Flow<List<FixedObligation>>

    @Query("SELECT * FROM OnlineObligation WHERE deleted_at IS NULL ORDER BY name ASC")
    suspend fun getAll(): List<FixedObligation>

    @Query("SELECT * FROM OnlineObligation WHERE id = :id")
    suspend fun getById(id: Long): FixedObligation?

    @Query("SELECT COUNT(*) FROM OnlineObligation WHERE deleted_at IS NULL")
    suspend fun count(): Int

    @Query("UPDATE OnlineObligation SET deleted_at = :deletedAt, updated_at = :updatedAt WHERE id = :id")
    suspend fun softDelete(id: Long, deletedAt: LocalDate, updatedAt: LocalDate)
}
