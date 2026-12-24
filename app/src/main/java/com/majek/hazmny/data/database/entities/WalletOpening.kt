package com.majek.hazmny.data.database.entities

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.PrimaryKey
import java.time.LocalDate

/**
 * الرصيد الافتتاحي لمحفظة، وتاريخ السريان.
 *
 * التاريخ **واحد لكل المحافظ** ومربوط بتاريخ الحركة نفسها مش بتاريخ إدخالها: أي حركة
 * بتاريخ أحدث من [asOf] بتحرّك الرصيد، وأي حركة بتاريخ [asOf] أو أقدم جوّه الرصيد
 * اللي كتبه، فمابتحرّكوش. الحركة القديمة اللي بيتسجلها بعدين بتحسب في الظرف وبتفضل
 * برّة المحفظة، لأنها محسوبة أصلاً في الرصيد الافتتاحي.
 */
@Entity(tableName = "WalletOpening")
data class WalletOpening(
    @PrimaryKey
    @ColumnInfo(name = "wallet")
    val wallet: String,
    @ColumnInfo(name = "opening_piastres")
    val openingPiastres: Long,
    @ColumnInfo(name = "as_of")
    val asOf: LocalDate,
    @ColumnInfo(name = "created_at")
    val createdAt: LocalDate = LocalDate.now(),
    @ColumnInfo(name = "updated_at")
    val updatedAt: LocalDate = LocalDate.now()
)
