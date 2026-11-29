package com.majek.hazmny.data.database.entities

import androidx.room.Entity
import androidx.room.PrimaryKey

/**
 * تعريف الظرف (قالب الظرف) - ليس مرتبطاً بشهر محدد.
 * مثال: "مصروف البيت"، "علما"، "يونس".
 */
@Entity(tableName = "Envelope")
data class Envelope(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val name: String,
    val sortOrder: Int = 0,
    val isActive: Boolean = true,
    val createdAt: java.time.LocalDate = java.time.LocalDate.now(),
    val updatedAt: java.time.LocalDate = java.time.LocalDate.now(),
    val deletedAt: java.time.LocalDate? = null
)