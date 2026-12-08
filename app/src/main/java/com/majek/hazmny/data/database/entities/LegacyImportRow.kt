package com.majek.hazmny.data.database.entities

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import java.time.LocalDate

/**
 * One row of the old app's data, remembered by the id it had there.
 *
 * Importing the same backup twice must not double his money, and the new app's rows carry
 * their own ids, so the only way to know a 1.2 row is already here is to write down the id
 * it came with. The id is unique: a second run skips it instead of adding it again.
 */
@Entity(
    tableName = "LegacyImportRow",
    indices = [Index(value = ["legacy_id"], unique = true)]
)
data class LegacyImportRow(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0L,
    /** The id the row had in the 1.2 backup. */
    @ColumnInfo(name = "legacy_id")
    val legacyId: String,
    /** The month it landed in, so a report can say where it went. */
    @ColumnInfo(name = "month_id")
    val monthId: Long,
    @ColumnInfo(name = "imported_at")
    val importedAt: LocalDate = LocalDate.now()
)
