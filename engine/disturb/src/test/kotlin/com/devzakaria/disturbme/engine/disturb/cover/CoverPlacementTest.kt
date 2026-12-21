package com.devzakaria.disturbme.engine.disturb.cover

import com.devzakaria.disturbme.core.model.CoverEndAction
import com.devzakaria.disturbme.core.model.CoverLook
import com.devzakaria.disturbme.core.model.CoverMessage
import com.devzakaria.disturbme.core.model.Strictness
import com.devzakaria.disturbme.core.testing.SampleRules
import com.google.common.truth.Truth.assertThat
import java.time.Instant
import java.time.LocalDateTime
import java.time.ZoneId
import org.junit.Test

class CoverPlacementTest {
    private val zone = ZoneId.of("Asia/Dhaka")
    private val dialer = setOf("com.google.android.dialer")

    private fun session(scope: List<String> = emptyList(), allowed: List<String> = emptyList()) = CoverSession(
        ruleId = 1,
        ruleName = "r",
        occurrenceKey = "k",
        waqt = null,
        startElapsed = 0,
        startWall = Instant.EPOCH,
        durationMillis = 60_000,
        message = CoverMessage.RandomVerse,
        look = CoverLook.SKY,
        strictness = Strictness.NORMAL,
        emergencyEnabled = true,
        emergencyUnlockMinutes = 5,
        endAction = CoverEndAction.CLOSE,
        allowedPackages = allowed,
        scopePackages = scope,
    )

    @Test
    fun appLimitCoversItsAppsForTheCooldown() {
        val (duration, scope) = CoverPlacement.shape(
            SampleRules.facebook(),
            LocalDateTime.parse("2026-12-20T10:00").atZone(zone),
        )
        assertThat(duration).isEqualTo(15 * 60_000L)
        assertThat(scope).containsExactly("com.facebook.katana")
    }

    @Test
    fun scheduleCoversUntilTheWindowEnds() {
        val (duration, scope) = CoverPlacement.shape(
            SampleRules.study(),
            LocalDateTime.parse("2026-12-20T21:15").atZone(zone),
        )
        assertThat(duration).isEqualTo(45 * 60_000L) // 20:00–22:00
        assertThat(scope).isEmpty()
        // Overnight: 23:30–06:00 at 01:00 → 5 hours.
        val (night, _) = CoverPlacement.shape(SampleRules.sleep(), LocalDateTime.parse("2026-12-21T01:00").atZone(zone))
        assertThat(night).isEqualTo(5 * 60 * 60_000L)
    }

    @Test
    fun prayerCoverUsesTheRuleLength() {
        val (duration, scope) = CoverPlacement.shape(
            SampleRules.prayer(),
            LocalDateTime.parse("2026-12-20T15:40").atZone(zone),
        )
        assertThat(duration).isEqualTo(10 * 60_000L)
        assertThat(scope).isEmpty()
    }

    @Test
    fun scopedCoverOnlyOnItsApps() {
        val s = session(scope = listOf("com.facebook.katana"))
        assertThat(CoverPlacement.shouldStepAside(s, "com.facebook.katana") { dialer }).isFalse()
        assertThat(CoverPlacement.shouldStepAside(s, "com.android.launcher") { dialer }).isTrue()
    }

    @Test
    fun wholePhoneCoverStepsAsideForDialerAndAllowedApps() {
        val s = session(allowed = listOf("com.quran.labs.androidquran"))
        assertThat(CoverPlacement.shouldStepAside(s, "com.google.android.dialer") { dialer }).isTrue()
        assertThat(CoverPlacement.shouldStepAside(s, "com.quran.labs.androidquran") { dialer }).isTrue()
        assertThat(CoverPlacement.shouldStepAside(s, "com.facebook.katana") { dialer }).isFalse()
    }

    @Test
    fun unknownForegroundKeepsCovering() {
        assertThat(CoverPlacement.shouldStepAside(session(scope = listOf("x")), null) { dialer }).isFalse()
    }

    @Test
    fun longCoversAlwaysKeepEmergency() {
        assertThat(CoverPlacement.emergencyAvailable(ruleAllows = false, durationMillis = 30 * 60_000L)).isFalse()
        assertThat(CoverPlacement.emergencyAvailable(ruleAllows = false, durationMillis = 2 * 60 * 60_000L)).isTrue()
        assertThat(CoverPlacement.emergencyAvailable(ruleAllows = true, durationMillis = 5 * 60_000L)).isTrue()
    }
}
