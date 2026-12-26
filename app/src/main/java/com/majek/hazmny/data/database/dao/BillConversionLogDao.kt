package com.majek.hazmny.data.database.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import com.majek.hazmny.data.database.entities.BillConversionLog

/** قراءة سجل التحويل بس: الترقية هي اللي بتكتب فيه، والشاشات مبتكتبش. */
@Dao
interface BillConversionLogDao {

    @Query("SELECT * FROM BillConversionLog ORDER BY id ASC")
    suspend fun getAll(): List<BillConversionLog>

    @Query("SELECT COUNT(*) FROM BillConversionLog")
    suspend fun count(): Int

    @Insert
    suspend fun insert(row: BillConversionLog): Long
}
