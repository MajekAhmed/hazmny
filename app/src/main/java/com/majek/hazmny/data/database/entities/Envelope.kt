package com.majek.hazmny.data.database.entities

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.PrimaryKey
import java.time.LocalDate

/**
 * Envelope template (a reusable budget bucket), not tied to a month.
 * Examples: ظرف مصروف البيت، ظرف المواصلات، ظرف الطوارئ.
 */
@Entity(tableName = "Envelope")
data class Envelope(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0L,
    val name: String,
    /** Icon key chosen by the owner; null means "infer one from the name". */
    val icon: String? = null,
    /** Colour key chosen by the owner; null means "infer one from the name". */
    val color: String? = null,
    /**
     * How this envelope works. [KIND_ITEMS] carries fixed بنود with their own values and a
     * مسدد mark, like المرافق and الأقساط; [KIND_VARIABLE] has no بنود at all and takes a
     * spend each time he makes one, like مصروف البيت and شخصيه.
     */
    @ColumnInfo(name = "kind")
    val kind: String = KIND_ITEMS,
    @ColumnInfo(name = "sort_order")
    val sortOrder: Int = 0,
    @ColumnInfo(name = "is_active")
    val isActive: Boolean = true,
    @ColumnInfo(name = "created_at")
    val createdAt: LocalDate = LocalDate.now(),
    @ColumnInfo(name = "updated_at")
    val updatedAt: LocalDate = LocalDate.now(),
    @ColumnInfo(name = "deleted_at")
    val deletedAt: LocalDate? = null
) {
    companion object {
        /** Fixed بنود with their own values and a مسدد mark: المرافق, الأقساط. */
        const val KIND_ITEMS = "items"

        /** No بنود: he enters each spend as it happens, like مصروف البيت and شخصيه. */
        const val KIND_VARIABLE = "variable"

        /** Only these two, so a stored value can never quietly mean something else. */
        fun isValidKind(kind: String): Boolean = kind == KIND_ITEMS || kind == KIND_VARIABLE
    }
}
