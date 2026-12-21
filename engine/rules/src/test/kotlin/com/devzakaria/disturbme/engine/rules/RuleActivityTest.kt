package com.devzakaria.disturbme.engine.rules

import com.devzakaria.disturbme.core.testing.SampleRules
import com.google.common.truth.Truth.assertThat
import java.time.Duration
import java.time.LocalDateTime
import java.time.ZoneId
import org.junit.Test

class RuleActivityTest {
    private val engine = RuleEngine()
    private val zone = ZoneId.of("Asia/Dhaka")
    private fun at(s: String) = LocalDateTime.parse(s).atZone(zone)

    @Test
    fun scheduleIsActiveOnlyInsideItsWindow() {
        val study = SampleRules.study() // 20:00–22:00
        val inside = at("2026-12-20T21:00")
        val outside = at("2026-12-20T18:00")
        assertThat(RuleActivity.isActive(study, inside, engine.isActive(study, inside), null, null)).isTrue()
        assertThat(RuleActivity.isActive(study, outside, engine.isActive(study, outside), null, null)).isFalse()
    }

    @Test
    fun prayerIsActiveWhenTheNextDisturbIsNear() {
        val prayer = SampleRules.prayer()
        val now = at("2026-12-20T15:30")
        val soon = now.toInstant().plus(Duration.ofMinutes(10))
        val later = now.toInstant().plus(Duration.ofHours(2))
        assertThat(RuleActivity.isActive(prayer, now, true, null, soon)).isTrue()
        assertThat(RuleActivity.isActive(prayer, now, true, null, later)).isFalse()
        assertThat(RuleActivity.isActive(prayer, now, true, null, null)).isFalse()
    }

    @Test
    fun aRuleWhoseCoverIsShowingIsActive() {
        val prayer = SampleRules.prayer()
        assertThat(RuleActivity.isActive(prayer, at("2026-12-20T15:50"), true, prayer.id, null)).isTrue()
    }

    @Test
    fun appLimitIsActiveInsideItsDays() {
        val fb = SampleRules.facebook()
        val now = at("2026-12-20T10:00")
        assertThat(RuleActivity.isActive(fb, now, engine.isActive(fb, now), null, null)).isTrue()
        assertThat(
            RuleActivity.isActive(
                fb.copy(enabled = false),
                now,
                engine.isActive(fb.copy(enabled = false), now),
                null,
                null,
            ),
        )
            .isFalse()
    }
}
