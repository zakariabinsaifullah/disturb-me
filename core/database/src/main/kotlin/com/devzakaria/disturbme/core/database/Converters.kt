package com.devzakaria.disturbme.core.database

import androidx.room.TypeConverter
import java.time.Instant
import java.time.LocalDate

/** Instants are stored as epoch milliseconds, dates as epoch days (so ranges can be queried with < and >). */
internal class Converters {
    @TypeConverter
    fun instantToMillis(value: Instant?): Long? = value?.toEpochMilli()

    @TypeConverter
    fun millisToInstant(value: Long?): Instant? = value?.let(Instant::ofEpochMilli)

    @TypeConverter
    fun dateToEpochDay(value: LocalDate?): Long? = value?.toEpochDay()

    @TypeConverter
    fun epochDayToDate(value: Long?): LocalDate? = value?.let(LocalDate::ofEpochDay)
}
