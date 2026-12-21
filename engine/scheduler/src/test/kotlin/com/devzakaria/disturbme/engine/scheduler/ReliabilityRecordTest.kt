package com.devzakaria.disturbme.engine.scheduler

import com.google.common.truth.Truth.assertThat
import java.time.Instant
import org.junit.Test

class ReliabilityRecordTest {
    private val due = Instant.parse("2026-12-21T10:00:00Z")

    @Test
    fun verdictFollowsHowLateTheTestCame() {
        assertThat(ReliabilityRecord().testOutcome(due)).isEqualTo(TestOutcome.NOT_RUN)
        val waiting = ReliabilityRecord(testScheduledFor = due)
        assertThat(waiting.testOutcome(due.minusSeconds(30))).isEqualTo(TestOutcome.WAITING)
        assertThat(waiting.testOutcome(due.plusSeconds(4 * 60))).isEqualTo(TestOutcome.WAITING)
        assertThat(waiting.testOutcome(due.plusSeconds(6 * 60))).isEqualTo(TestOutcome.MISSED)
        val onTime = waiting.copy(testFiredAt = due.plusSeconds(3))
        assertThat(onTime.testOutcome(due)).isEqualTo(TestOutcome.ON_TIME)
        assertThat(onTime.testDelaySeconds).isEqualTo(3)
        assertThat(waiting.copy(testFiredAt = due.plusSeconds(400)).testOutcome(due)).isEqualTo(TestOutcome.LATE)
    }
}
