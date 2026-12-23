package com.majek.hazmny.data.database.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Update
import com.majek.hazmny.data.database.entities.Card
import java.time.LocalDate

@Dao
interface CardDao {

    @Query("SELECT * FROM Card WHERE deleted_at IS NULL ORDER BY sort_order ASC, id ASC")
    suspend fun getActive(): List<Card>

    @Query("SELECT * FROM Card WHERE id = :id")
    suspend fun getById(id: Long): Card?

    @Insert
    suspend fun insert(card: Card): Long

    @Update
    suspend fun update(card: Card)

    @Query("UPDATE Card SET deleted_at = :now, updated_at = :now WHERE id = :id")
    suspend fun softDelete(id: Long, now: LocalDate)

    @Query("SELECT COUNT(*) FROM Card WHERE deleted_at IS NULL")
    suspend fun count(): Int
}
