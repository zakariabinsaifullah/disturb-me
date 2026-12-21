package com.devzakaria.disturbme.core.model

import com.google.common.truth.Truth.assertThat
import java.time.DayOfWeek
import java.time.LocalTime
import kotlinx.serialization.json.Json
import org.junit.Test

class ModelTest {
    @Test
    fun activeDaysMask() {
        val days = ActiveDays.of(DayOfWeek.FRIDAY, DayOfWeek.MONDAY)
        assertThat(DayOfWeek.FRIDAY in days).isTrue()
        assertThat(DayOfWeek.SUNDAY in days).isFalse()
        assertThat(days.with(DayOfWeek.FRIDAY, false).days).containsExactly(DayOfWeek.MONDAY)
        assertThat(ActiveDays.SAT_TO_THU.days).doesNotContain(DayOfWeek.FRIDAY)
        assertThat(ActiveDays.EVERY_DAY.isEveryDay).isTrue()
    }

    @Test
    fun activeHoursWholeDayAndOvernight() {
        val whole = ActiveHours(0, 0)
        assertThat(LocalTime.of(3, 0) in whole).isTrue()
        val night = ActiveHours.of(LocalTime.of(23, 30), LocalTime.of(6, 0))
        assertThat(night.crossesMidnight).isTrue()
        assertThat(LocalTime.of(5, 59) in night).isTrue()
        assertThat(night.isInEarlyMorningTail(LocalTime.of(5, 59))).isTrue()
        assertThat(night.isInEarlyMorningTail(LocalTime.of(23, 45))).isFalse()
    }

    @Test
    fun triggerAndCoverSurviveJson() {
        val json = Json
        val triggers = listOf<Trigger>(
            Trigger.Prayer(setOf(Waqt.FAJR, Waqt.ISHA), jumuah = true),
            Trigger.AppLimit(listOf("com.facebook.katana"), continuousLimitMinutes = 30),
            Trigger.Schedule(ActiveHours(20 * 60, 22 * 60), listOf("com.google.android.youtube")),
        )
        triggers.forEach { t ->
            assertThat(
                json.decodeFromString(Trigger.serializer(), json.encodeToString(Trigger.serializer(), t)),
            ).isEqualTo(t)
        }
        val cover = CoverScreenConfig(message = CoverMessage.Custom("Pray first"), endAction = CoverEndAction.CHECK_IN)
        assertThat(
            json.decodeFromString(
                CoverScreenConfig.serializer(),
                json.encodeToString(CoverScreenConfig.serializer(), cover),
            ),
        )
            .isEqualTo(cover)
    }

    @Test(expected = IllegalArgumentException::class)
    fun appLimitNeedsALimit() {
        Trigger.AppLimit(listOf("com.facebook.katana"))
    }

    @Test
    fun builtInContentIdsAreUnique() {
        assertThat(BuiltInContent.messages.map { it.id }).containsNoDuplicates()
        assertThat(BuiltInContent.verses.map { it.id }).containsNoDuplicates()
        assertThat(AppPresets.all.map { it.packageName }).containsNoDuplicates()
    }
}
