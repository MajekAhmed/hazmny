package com.majek.hazmny.data.database.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import com.majek.hazmny.data.database.entities.IncomeSource
import java.time.LocalDate

@Dao
interface IncomeSourceDao {

    @Query("SELECT * FROM IncomeSource WHERE deleted_at IS NULL ORDER BY sort_order, id")
    suspend fun getActive(): List<IncomeSource>

    @Query("SELECT * FROM IncomeSource WHERE id = :id")
    suspend fun getById(id: Long): IncomeSource?

    /** The permanent salary row: created once, never renamed and never removed. */
    @Query("SELECT * FROM IncomeSource WHERE is_salary = 1 LIMIT 1")
    suspend fun getSalarySource(): IncomeSource?

    @Query("SELECT * FROM IncomeSource WHERE name = :name AND deleted_at IS NULL LIMIT 1")
    suspend fun findByName(name: String): IncomeSource?

    @Insert
    suspend fun insert(source: IncomeSource): Long

    @Query("UPDATE IncomeSource SET name = :name, updated_at = :now WHERE id = :id")
    suspend fun rename(id: Long, name: String, now: LocalDate)

    @Query(
        "UPDATE IncomeSource SET deleted_at = :now, is_active = 0, updated_at = :now WHERE id = :id"
    )
    suspend fun softDelete(id: Long, now: LocalDate)

    /**
     * Every row, including the ones hidden from the screens, for the backup file: a copy
     * that leaves out a deleted row would restore a different app than the one he had.
     */
    @Query("SELECT * FROM IncomeSource")
    suspend fun getAllForBackup(): List<IncomeSource>
}
