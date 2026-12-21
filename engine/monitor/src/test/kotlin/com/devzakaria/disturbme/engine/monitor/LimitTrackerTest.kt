package com.devzakaria.disturbme.engine.monitor

import com.devzakaria.disturbme.core.model.DisturbStep
import com.devzakaria.disturbme.core.model.DisturbType
import com.devzakaria.disturbme.core.model.Rule
import com.devzakaria.disturbme.core.model.Trigger
import com.google.common.truth.Truth.assertThat
import java.time.Instant
import java.time.LocalDate
import org.junit.Test

class LimitTrackerTest {
    private val fb = "com.facebook.katana"
    private val ig = "com.instagram.android"
    private val yt = "com.google.android.youtube"
    private val day = LocalDate.of(2026, 12, 20)
    private var now = Instant.parse("2026-12-20T08:00:00Z")

    private fun rule(
        id: Long,
        continuous: Int? = null,
        daily: Int? = null,
        packages: List<String> = listOf(fb, ig),
        gap: Int = 5,
    ) = Rule(
        id = id,
        name = "Social",
        trigger = Trigger.AppLimit(
            packages,
            continuousLimitMinutes = continuous,
            dailyLimitMinutes = daily,
            resetGapMinutes = gap,
        ),
        steps = listOf(DisturbStep(DisturbType.COVER_SCREEN)),
    )

    /** Spends [seconds] in [pkg], one tick per second. */
    private fun LimitTracker.use(
        pkg: String?,
        seconds: Int,
        active: Set<Long> = setOf(1, 2),
        covered: Boolean = false,
    ): List<LimitEvent> = (1..seconds).flatMap {
        now = now.plusSeconds(1)
        tick(now, day, pkg, 1_000, active, covered)
    }

    @Test
    fun continuousLimitWarnsThenBlocks() {
        val t = LimitTracker(listOf(rule(1, continuous = 10)), day)
        val events = t.use(fb, 10 * 60)
        assertThat(events.filterIsInstance<LimitEvent.Warning>().map { it.minutesLeft }).containsExactly(5, 1).inOrder()
        assertThat(
            events.filterIsInstance<LimitEvent.LimitReached>(),
        ).containsExactly(LimitEvent.LimitReached(1, LimitKind.CONTINUOUS))
    }

    @Test
    fun switchingAppsInTheGroupDoesNotResetTheClock() {
        val t = LimitTracker(listOf(rule(1, continuous = 10)), day)
        val events = t.use(fb, 6 * 60) + t.use(ig, 4 * 60)
        assertThat(events.filterIsInstance<LimitEvent.LimitReached>()).hasSize(1)
    }

    @Test
    fun aShortBreakDoesNotResetButTheGapDoes() {
        val t = LimitTracker(listOf(rule(1, continuous = 10, gap = 5)), day)
        t.use(fb, 8 * 60)
        t.use(null, 2 * 60) // a 2-minute break: still counting
        assertThat(t.use(fb, 2 * 60).filterIsInstance<LimitEvent.LimitReached>()).hasSize(1)

        val fresh = LimitTracker(listOf(rule(1, continuous = 10, gap = 5)), day)
        fresh.use(fb, 8 * 60)
        fresh.use(yt, 5 * 60) // away for the whole gap: reset
        assertThat(fresh.use(fb, 2 * 60).filterIsInstance<LimitEvent.LimitReached>()).isEmpty()
    }

    @Test
    fun dailyLimitCountsAllGroupAppsAndBlocksAgainOnReturn() {
        val t = LimitTracker(listOf(rule(1, daily = 10)), day, savedToday = mapOf(ig to 7 * 60_000L))
        val first = t.use(fb, 3 * 60)
        assertThat(first.filterIsInstance<LimitEvent.LimitReached>()).hasSize(1)
        t.use(null, 30)
        assertThat(t.use(ig, 5).filterIsInstance<LimitEvent.LimitReached>()).hasSize(1)
        // Staying in the app doesn't fire every second.
        assertThat(t.use(ig, 30).filterIsInstance<LimitEvent.LimitReached>()).isEmpty()
    }

    @Test
    fun inactiveRulesCountButDoNotBlock() {
        val t = LimitTracker(listOf(rule(1, continuous = 1)), day)
        assertThat(
            t.use(fb, 2 * 60, active = emptySet()),
        ).doesNotContain(LimitEvent.LimitReached(1, LimitKind.CONTINUOUS))
        assertThat(t.todayMillis[fb]).isEqualTo(2 * 60_000L)
    }

    @Test
    fun coveredTimeIsNotUsage() {
        val t = LimitTracker(listOf(rule(1, daily = 60)), day)
        t.use(fb, 60)
        t.use(fb, 60, covered = true)
        assertThat(t.todayMillis[fb]).isEqualTo(60_000L)
    }

    @Test
    fun sessionsEndWhenTheAppChanges() {
        val t = LimitTracker(emptyList(), day)
        val events = t.use(fb, 30) + t.use(yt, 10) + t.flush(now)
        val sessions = events.filterIsInstance<LimitEvent.SessionEnded>()
        assertThat(sessions.map { it.packageName }).containsExactly(fb, yt).inOrder()
        assertThat(sessions.first().end.epochSecond - sessions.first().start.epochSecond).isEqualTo(30)
    }

    @Test
    fun midnightResetsDailyTotals() {
        val t = LimitTracker(listOf(rule(1, daily = 10)), day)
        t.use(fb, 60)
        now = now.plusSeconds(1)
        t.tick(now, day.plusDays(1), fb, 1_000, setOf(1))
        assertThat(t.todayMillis[fb]).isEqualTo(1_000L)
    }
}
