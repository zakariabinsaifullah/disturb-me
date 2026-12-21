package com.devzakaria.disturbme.core.model

import java.time.DayOfWeek
import java.time.LocalTime
import kotlinx.serialization.Serializable

private const val MINUTES_PER_HOUR = 60
private const val MINUTES_PER_DAY = 24 * MINUTES_PER_HOUR

/** The days of the week a rule is active, stored as a 7-bit mask (Monday = bit 0). */
@Serializable
@JvmInline
value class ActiveDays(val mask: Int) {
    init {
        require(mask in 0..ALL_MASK) { "Invalid day mask $mask" }
    }

    operator fun contains(day: DayOfWeek): Boolean = mask and day.bit() != 0

    fun with(day: DayOfWeek, active: Boolean): ActiveDays =
        ActiveDays(if (active) mask or day.bit() else mask and day.bit().inv())

    val days: Set<DayOfWeek> get() = DayOfWeek.entries.filter { it in this }.toSet()

    val isEveryDay: Boolean get() = mask == ALL_MASK

    companion object {
        private const val ALL_MASK = 0b111_1111
        val EVERY_DAY = ActiveDays(ALL_MASK)
        val NONE = ActiveDays(0)

        fun of(vararg days: DayOfWeek): ActiveDays = ActiveDays(days.fold(0) { acc, d -> acc or d.bit() })

        /** Saturday to Thursday: the Bangladeshi work and school week. */
        val SAT_TO_THU = of(
            DayOfWeek.SATURDAY,
            DayOfWeek.SUNDAY,
            DayOfWeek.MONDAY,
            DayOfWeek.TUESDAY,
            DayOfWeek.WEDNESDAY,
            DayOfWeek.THURSDAY,
        )
    }
}

private fun DayOfWeek.bit(): Int = 1 shl (value - 1)

/**
 * A daily time window in minutes after midnight, e.g. 23:30–06:00. If [endMinute] is not after [startMinute],
 * the window crosses midnight. Start is inclusive, end exclusive. Equal start and end mean the whole day.
 */
@Serializable
data class ActiveHours(val startMinute: Int, val endMinute: Int) {
    init {
        require(startMinute in 0 until MINUTES_PER_DAY && endMinute in 0 until MINUTES_PER_DAY) {
            "Minutes must be within a day: $startMinute–$endMinute"
        }
    }

    val crossesMidnight: Boolean get() = endMinute <= startMinute && !isWholeDay

    val isWholeDay: Boolean get() = startMinute == endMinute

    /** Whether [time] is inside the window. */
    operator fun contains(time: LocalTime): Boolean {
        val m = time.minuteOfDay()
        return when {
            isWholeDay -> true
            crossesMidnight -> m >= startMinute || m < endMinute
            else -> m in startMinute until endMinute
        }
    }

    /** True when [time] is in the part of an overnight window that belongs to the previous day's start. */
    fun isInEarlyMorningTail(time: LocalTime): Boolean = crossesMidnight && time.minuteOfDay() < endMinute

    companion object {
        fun of(start: LocalTime, end: LocalTime) = ActiveHours(start.minuteOfDay(), end.minuteOfDay())
    }
}

private fun LocalTime.minuteOfDay(): Int = hour * MINUTES_PER_HOUR + minute
