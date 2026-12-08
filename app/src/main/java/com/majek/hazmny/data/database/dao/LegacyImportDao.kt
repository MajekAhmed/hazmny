package com.majek.hazmny.data.database.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.majek.hazmny.data.database.entities.LegacyImportRow

/** Which 1.2 rows are already here, so a second import cannot double his money. */
@Dao
interface LegacyImportDao {

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insert(row: LegacyImportRow): Long

    /** Every 1.2 id already imported. */
    @Query("SELECT `legacy_id` FROM `LegacyImportRow`")
    suspend fun allLegacyIds(): List<String>

    @Query("SELECT COUNT(*) FROM `LegacyImportRow`")
    suspend fun count(): Int

    /** How many rows came from one month, for the report after an import. */
    @Query("SELECT COUNT(*) FROM `LegacyImportRow` WHERE `month_id` = :monthId")
    suspend fun countForMonth(monthId: Long): Int
}
