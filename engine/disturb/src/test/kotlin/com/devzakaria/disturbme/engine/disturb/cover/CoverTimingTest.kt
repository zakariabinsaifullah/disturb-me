package com.devzakaria.disturbme.engine.disturb.cover

import com.devzakaria.disturbme.core.model.CoverEndAction
import com.devzakaria.disturbme.core.model.CoverLook
import com.devzakaria.disturbme.core.model.CoverMessage
import com.devzakaria.disturbme.core.model.Strictness
import com.devzakaria.disturbme.core.model.Waqt
import com.google.common.truth.Truth.assertThat
import java.time.Instant
import org.junit.Test

class CoverTimingTest {
    private val start = Instant.parse("2026-12-20T09:40:00Z")

    private fun session(durationMin: Long = 10, startElapsed: Long = 1_000_000) = CoverSession(
        ruleId = 1,
        ruleName = "Salah",
        occurrenceKey = "2026-12-20/ASR",
        waqt = Waqt.ASR,
        startElapsed = startElapsed,
        startWall = start,
        durationMillis = durationMin * 60_000,
        message = CoverMessage.RandomVerse,
        look = CoverLook.SKY,
        strictness = Strictness.NORMAL,
        emergencyEnabled = true,
        emergencyUnlockMinutes = 5,
        endAction = CoverEndAction.CHECK_IN,
        allowedPackages = emptyList(),
    )

    @Test
    fun countsDownWithElapsedTime() {
        val s = session()
        val left = CoverTiming.remainingMillis(s, s.startElapsed + 60_000, start.plusSeconds(60))
        assertThat(left).isEqualTo(9 * 60_000L)
    }

    @Test
    fun changingTheClockDoesNotEndTheCover() {
        val s = session()
        // The user sets the clock 3 hours ahead one minute in: still 9 minutes left.
        val left = CoverTiming.remainingMillis(s, s.startElapsed + 60_000, start.plusSeconds(3 * 3600))
        assertThat(left).isEqualTo(9 * 60_000L)
    }

    @Test
    fun afterARebootWallTimeIsUsed() {
        val s = session()
        // elapsedRealtime restarted near zero; 4 minutes of real time have passed.
        assertThat(CoverTiming.remainingMillis(s, 5_000, start.plusSeconds(240))).isEqualTo(6 * 60_000L)
    }

    @Test
    fun neverNegative() {
        val s = session()
        val left = CoverTiming.remainingMillis(s, s.startElapsed + 3_600_000, start.plusSeconds(3600))
        assertThat(left).isEqualTo(0)
    }

    @Test
    fun laterEndingCoverWins() {
        val prayer = session(durationMin = 15)
        val limit = session(durationMin = 5).copy(ruleId = 2)
        val now = prayer.startElapsed + 60_000
        assertThat(CoverTiming.pickLaterEnding(prayer, limit, now, start).ruleId).isEqualTo(1)
        assertThat(CoverTiming.pickLaterEnding(limit, prayer, now, start).ruleId).isEqualTo(1)
    }

    @Test
    fun pausedUntilElapsed() {
        val s = session().copy(pausedUntilElapsed = 2_000_000)
        assertThat(CoverTiming.isPaused(s, 1_999_999)).isTrue()
        assertThat(CoverTiming.isPaused(s, 2_000_000)).isFalse()
    }

    @Test
    fun aPauseFromBeforeARebootIsOver() {
        // Paused until elapsed 5,300,000 on the old boot; after a reboot the clock reads 40,000.
        val s = session().copy(pausedUntilElapsed = 5_300_000)
        assertThat(CoverTiming.isPaused(s, 40_000)).isFalse()
        assertThat(CoverTiming.isPaused(s, 5_000_000)).isTrue()
    }

    @Test
    fun oldUnansweredCheckInIsDropped() {
        val s = session().copy(awaitingCheckIn = true)
        assertThat(CoverTiming.checkInExpired(s, start.plusSeconds(30 * 60))).isFalse()
        assertThat(CoverTiming.checkInExpired(s, start.plusSeconds(24 * 60 * 60))).isTrue()
        assertThat(CoverTiming.checkInExpired(session(), start.plusSeconds(24 * 60 * 60))).isFalse()
    }
}
