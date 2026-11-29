package com.majek.hazmny.data.database.entities

import androidx.room.Entity
import androidx.room.PrimaryKey
import java.time.LocalDate

/**
 * التزام أون لاين ثابت (مثل إنترنت، تأمين، موبايل).
 * لا يرتبط بشهر محدد - يتكرر شهرياً حتى تاريخ النهاية.
 */
@Entity(tableName = "OnlineObligation")
data class OnlineObligation(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val name: String,
    val amount: Long, // in piastres
    val category: String,
    val paymentTool: String, // حساب بنكي / كارت مشتريات / نقداً
    val startDate: LocalDate?,
    val endDate: LocalDate?,
    val priority: Int = 0,
    val isActive: Boolean = true,
    val createdAt: LocalDate = LocalDate.now(),
    val updatedAt: LocalDate = LocalDate.now(),
    val deletedAt: LocalDate? = null // soft delete
)