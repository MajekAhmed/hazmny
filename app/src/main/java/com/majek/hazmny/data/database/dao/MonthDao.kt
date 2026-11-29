package com.majek.hazmny.data.database.dao

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.majek.hazmny.data.database.entities.Month
import kotlinx.coroutines.flow.Flow
import java.time.LocalDate

@Dao
interface MonthDao {

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(month: Month): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(vararg months: Month)

    @Update
    suspend fun update(month: Month)

    @Delete
    suspend fun delete(month: Month)

    @Query("SELECT * FROM Month ORDER BY year DESC, month DESC")
    suspend fun getAll(): List<Month>

    /** Reactive list for Compose screens. */
    @Query("SELECT * FROM Month ORDER BY year DESC, month DESC")
    fun observeAll(): Flow<List<Month>>

    @Query("SELECT * FROM Month WHERE id = :id")
    suspend fun getById(id: Long): Month?

    @Query("SELECT * FROM Month WHERE month = :month AND year = :year")
    suspend fun getByMonthYear(month: Int, year: Int): Month?

    @Query("SELECT * FROM Month WHERE isClosed = 0 ORDER BY year DESC, month DESC")
    suspend fun getOpenMonths(): List<Month>

    @Query("SELECT * FROM Month ORDER BY year DESC, month DESC LIMIT 1")
    suspend fun getLatestMonth(): Month?

    @Query("UPDATE Month SET isClosed = 1, updatedAt = :updatedAt WHERE id = :id")
    suspend fun closeMonth(id: Long, updatedAt: LocalDate)

    @Query("DELETE FROM Month WHERE id = :id")
    suspend fun deleteById(id: Long)
}