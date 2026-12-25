package com.majek.hazmny.data.database.dao

import androidx.room.ColumnInfo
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

    /**
     * «محتاج قرار»: فاتورة اسمها زي بند جوه ظرف في الشهر ده، بس المبلغ مختلف.
     *
     * الترقية مبتلمسش الصفوف دي — بندوها بالفلوس اللي هو كتبها، والاختيار له هو. الصف
     * بيرجع بالرقمين مع بعض عشان الشاشة تقولهم في سطر واحد.
     */
    @Query(
        "SELECT o.id AS obligationId, o.name AS name, o.amount AS onlineAmount, " +
            "i.amount AS envelopeAmount, e.name AS envelopeName " +
            "FROM OnlineObligation o " +
            "INNER JOIN EnvelopeItem i ON i.name = o.name AND i.deleted_at IS NULL " +
            "AND i.amount <> o.amount " +
            "INNER JOIN MonthEnvelope me ON me.id = i.month_envelope_id " +
            "AND me.month_id = :monthId " +
            "INNER JOIN Envelope e ON e.id = me.envelope_id AND e.deleted_at IS NULL " +
            "WHERE o.envelope_id IS NULL AND o.deleted_at IS NULL AND o.end_date IS NULL " +
            "AND o.is_active = 1 " +
            "GROUP BY o.id ORDER BY o.name ASC"
    )
    suspend fun getMergeDecisions(monthId: Long): List<MergeDecisionRow>

    data class MergeDecisionRow(
        @ColumnInfo(name = "obligationId") val obligationId: Long,
        val name: String,
        @ColumnInfo(name = "onlineAmount") val onlineAmount: Long,
        @ColumnInfo(name = "envelopeAmount") val envelopeAmount: Long,
        @ColumnInfo(name = "envelopeName") val envelopeName: String
    )
}
