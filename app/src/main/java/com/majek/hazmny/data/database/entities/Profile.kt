package com.majek.hazmny.data.database.entities

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.PrimaryKey

/**
 * The owner's own details, in the same database as everything else so a backup carries them.
 *
 * One row, always id 1. The photo travels as base64 text rather than a file path: a path
 * points at one phone's folder and means nothing after a restore on another.
 */
@Entity(tableName = "Profile")
data class Profile(
    @PrimaryKey
    val id: Int = 1,
    val name: String = "",
    /** The chosen photo, downscaled to a small JPEG and base64-encoded; null when none. */
    @ColumnInfo(name = "avatar_base64")
    val avatarBase64: String? = null,
    @ColumnInfo(name = "updated_at")
    val updatedAt: Long = 0L
)
