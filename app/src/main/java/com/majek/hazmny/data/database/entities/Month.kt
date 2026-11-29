package com.majek.hazmny.data.database.entities

import androidx.room.Entity
import androidx.room.PrimaryKey
import java.time.LocalDate

/**
 * شهر budget واحد - يحتفظ بالراتب ويوم القبض والإغلاق.
 * المبالغ تُخزن بـ Integer (piastres) لتجنب أخطاء floating-point.
 */
@Entity(tableName = "Month")
data class Month(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val month: Int, // 1-12
    val year: Int,
    val salaryAmount: Long, // in piastres
    val salaryDay: Int, // 21-28
    val isClosed: Boolean = false,
    val createdAt: LocalDate = LocalDate.now(),
    val updatedAt: LocalDate = LocalDate.now()
)