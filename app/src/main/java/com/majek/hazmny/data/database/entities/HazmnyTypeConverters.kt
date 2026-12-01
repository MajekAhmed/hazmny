package com.majek.hazmny.data.database.entities

import androidx.room.TypeConverter
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

/**
 * Room converters: [LocalDate] is stored as epoch millis at the start of the day.
 * The class name avoids clashing with Room's own TypeConverters annotation.
 */
object HazmnyTypeConverters {

    @TypeConverter
    @JvmStatic
    fun fromLocalDate(date: LocalDate?): Long? {
        return date?.atStartOfDay(ZoneId.systemDefault())?.toInstant()?.toEpochMilli()
    }

    @TypeConverter
    @JvmStatic
    fun toLocalDate(millis: Long?): LocalDate? {
        return millis?.let {
            Instant.ofEpochMilli(it).atZone(ZoneId.systemDefault()).toLocalDate()
        }
    }

    @TypeConverter
    @JvmStatic
    fun fromPaymentMethod(method: PaymentMethod?): String? = method?.name

    @TypeConverter
    @JvmStatic
    fun toPaymentMethod(value: String?): PaymentMethod? = value?.let(PaymentMethod::valueOf)
}
