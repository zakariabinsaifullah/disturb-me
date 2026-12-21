package com.devzakaria.disturbme.engine.scheduler

import com.devzakaria.disturbme.core.data.repository.ScheduledAlarm
import com.devzakaria.disturbme.core.model.DisturbType
import com.devzakaria.disturbme.engine.rules.PlannedDisturb
import com.google.common.truth.Truth.assertThat
import java.time.Instant
import org.junit.Test

class AlarmAuditTest {
    private val now = Instant.parse("2026-12-21T10:00:00Z")

    private fun alarm(code: Int, minutesFromNow: Long) = ScheduledAlarm(
        code,
        PlannedDisturb(1, DisturbType.NOTIFICATION, now.plusSeconds(minutesFromNow * 60), "k$code"),
        exact = true,
    )

    @Test
    fun findsFutureAlarmsAndroidLost() {
        val record = listOf(alarm(1, 30), alarm(2, 60), alarm(3, -5))
        val held = setOf(1)
        assertThat(AlarmAudit.missing(record, now) { it in held }.map { it.requestCode }).containsExactly(2)
    }

    @Test
    fun nothingMissingWhenAllAreHeld() {
        assertThat(AlarmAudit.missing(listOf(alarm(1, 30)), now) { true }).isEmpty()
    }
}
