package com.devzakaria.disturbme.feature.insights

import com.google.common.truth.Truth.assertThat
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.YearMonth
import org.junit.Test

class MonthGridTest {
    @Test
    fun weeksStartOnSaturday() {
        // 1 December 2026 is a Tuesday: Sat, Sun, Mon are blank.
        val weeks = MonthGrid.weeks(YearMonth.of(2026, 12))
        assertThat(weeks.first().take(3)).containsExactly(null, null, null)
        assertThat(weeks.first()[3]).isEqualTo(LocalDate.of(2026, 12, 1))
        assertThat(weeks.all { it.size == 7 }).isTrue()
        assertThat(weeks.flatten().filterNotNull()).hasSize(31)
        assertThat(MonthGrid.weekDays.first()).isEqualTo(DayOfWeek.SATURDAY)
        assertThat(MonthGrid.weekDays.last()).isEqualTo(DayOfWeek.FRIDAY)
    }

    @Test
    fun monthStartingOnSaturdayHasNoBlankLead() {
        // 1 August 2026 is a Saturday.
        assertThat(MonthGrid.weeks(YearMonth.of(2026, 8)).first().first()).isEqualTo(LocalDate.of(2026, 8, 1))
    }
}
