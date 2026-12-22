package com.devzakaria.disturbme.engine.disturb.focus

import com.devzakaria.disturbme.core.model.Strictness
import com.devzakaria.disturbme.core.model.Trigger
import com.devzakaria.disturbme.engine.disturb.cover.CoverPlacement
import com.google.common.truth.Truth.assertThat
import java.time.LocalDateTime
import java.time.ZoneId
import org.junit.Test

class FocusNowTest {
    private val zone = ZoneId.of("Asia/Dhaka")

    @Test
    fun coversTheWholePhoneForAboutHalfAnHour() {
        val now = LocalDateTime.of(2026, 12, 22, 10, 7, 40).atZone(zone)
        val rule = FocusNow.rule("Focus now", now)
        val (millis, apps) = CoverPlacement.shape(rule, now)
        assertThat(apps).isEmpty()
        // 30 minutes and 20 seconds: never less than the half hour promised.
        assertThat(millis).isAtLeast(30 * 60_000L)
        assertThat(millis).isLessThan(31 * 60_000L)
        assertThat(rule.strictness).isEqualTo(Strictness.NORMAL)
        assertThat(rule.cover.emergencyEnabled).isTrue()
    }

    @Test
    fun worksAcrossMidnight() {
        val now = LocalDateTime.of(2026, 12, 22, 23, 50, 0).atZone(zone)
        val rule = FocusNow.rule("Focus now", now)
        assertThat((rule.trigger as Trigger.Schedule).window.endMinute).isEqualTo(21)
        assertThat(CoverPlacement.shape(rule, now).first).isEqualTo(31 * 60_000L)
    }
}
