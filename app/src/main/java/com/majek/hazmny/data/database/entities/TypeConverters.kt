package com.majek.hazmny.data.database.entities

import androidx.room.TypeConverter
import java.time.LocalDate

/**
 * محول لتخزين LocalDate كـ Long (timestamp بالمللي ثانية) في Room.
 */
object TypeConverters {

    @TypeConverter
    fun fromLocalDate(date: LocalDate?): Long? {
        return date?.atStartOfDay(java.time.ZoneId.systemDefault())?.toInstant()?.toEpochMilli()
    }

    @TypeConverter
    fun toLocalDate(millis: Long?): LocalDate? {
        return millis?.let {
            java.time.Instant.ofEpochMilli(it)
                .atZone(java.time.ZoneId.systemDefault())
                .toLocalDate()
        }
    }
}