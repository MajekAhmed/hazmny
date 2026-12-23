package com.majek.hazmny.data.database.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.majek.hazmny.data.database.entities.Month
import kotlinx.coroutines.flow.Flow
import java.time.LocalDate

@Dao
interface MonthDao {

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insert(month: Month): Long

    @Update
    suspend fun update(month: Month)

    @Query("SELECT * FROM Month ORDER BY year DESC, month DESC")
    suspend fun getAll(): List<Month>

    @Query("SELECT * FROM Month ORDER BY year DESC, month DESC")
    fun observeAll(): Flow<List<Month>>

    @Query("SELECT * FROM Month WHERE id = :id")
    suspend fun getById(id: Long): Month?

    @Query("SELECT * FROM Month WHERE month = :month AND year = :year")
    suspend fun getByMonthYear(month: Int, year: Int): Month?

    @Query("SELECT * FROM Month WHERE is_closed = 0 ORDER BY year DESC, month DESC")
    suspend fun getOpenMonths(): List<Month>

    @Query("SELECT * FROM Month ORDER BY year DESC, month DESC LIMIT 1")
    suspend fun getLatestMonth(): Month?

    /** The month right before the given one, whatever its state. */
    @Query(
        """
        SELECT * FROM Month
        WHERE (year * 12 + month) < (:year * 12 + :month)
        ORDER BY year DESC, month DESC
        LIMIT 1
        """
    )
    suspend fun getPreviousMonth(month: Int, year: Int): Month?

    @Query("UPDATE Month SET is_closed = 1, updated_at = :updatedAt WHERE id = :id")
    suspend fun closeMonth(id: Long, updatedAt: LocalDate)

    @Query("UPDATE Month SET salary_amount = :salary, salary_day = :payday, updated_at = :updatedAt WHERE id = :id")
    suspend fun updateSalary(id: Long, salary: Long, payday: Int, updatedAt: LocalDate)

    /** The payday moved, so the month's start moved and its name is written again with it. */
    @Query(
        """
        UPDATE Month
        SET salary_day = :payday, label_month = :labelMonth, label_year = :labelYear, updated_at = :updatedAt
        WHERE id = :id
        """
    )
    suspend fun updatePayday(id: Long, payday: Int, labelMonth: Int, labelYear: Int, updatedAt: LocalDate)
}
