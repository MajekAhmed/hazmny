package com.majek.hazmny.data.database.entities

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.PrimaryKey
import java.time.LocalDate

/**
 * A card or bank account he spends from, with its ceiling when he sets one.
 *
 * Nothing here is invented: a card with no ceiling set simply has none, and the screens say
 * so instead of drawing a limit he never gave.
 */
@Entity(tableName = "Card")
data class Card(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0L,
    val name: String,
    /** The last four digits, or null when he did not type them. Never a full number. */
    @ColumnInfo(name = "last_four")
    val lastFour: String? = null,
    /** The ceiling in piastres, or null when he has not set one. */
    @ColumnInfo(name = "limit_piastres")
    val limitPiastres: Long? = null,
    @ColumnInfo(name = "sort_order")
    val sortOrder: Int = 0,
    @ColumnInfo(name = "created_at")
    val createdAt: LocalDate = LocalDate.now(),
    @ColumnInfo(name = "updated_at")
    val updatedAt: LocalDate = LocalDate.now(),
    @ColumnInfo(name = "deleted_at")
    val deletedAt: LocalDate? = null
)
