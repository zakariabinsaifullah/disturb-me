package com.devzakaria.disturbme.feature.insights

import java.time.DayOfWeek
import java.time.LocalDate
import java.time.YearMonth

/**
 * The prayer calendar's layout (P8.16): weeks from Saturday to Friday, as in Bangladesh. Each week has 7 cells;
 * days outside [month] are null so the grid stays aligned.
 */
object MonthGrid {
    val WEEK_START: DayOfWeek = DayOfWeek.SATURDAY

    /** The 7 days of the week in display order, Saturday first. */
    val weekDays: List<DayOfWeek> = (0L until DAYS_IN_WEEK).map { WEEK_START.plus(it) }

    fun weeks(month: YearMonth): List<List<LocalDate?>> {
        val first = month.atDay(1)
        val lead = Math.floorMod(first.dayOfWeek.value - WEEK_START.value, DAYS_IN_WEEK.toInt())
        val cells = List(lead) { null } + (1..month.lengthOfMonth()).map { month.atDay(it) }
        return cells.chunked(DAYS_IN_WEEK.toInt()).map { week ->
            week + List(DAYS_IN_WEEK.toInt() - week.size) { null }
        }
    }

    private const val DAYS_IN_WEEK = 7L
}
