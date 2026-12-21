package com.devzakaria.disturbme.engine.scheduler

import com.devzakaria.disturbme.core.data.repository.ScheduledAlarm
import java.time.Instant

/** Compares our record of alarms with what Android still holds. */
object AlarmAudit {
    /** Future alarms we think are set but Android no longer has. Past ones are about to fire or already did. */
    fun missing(record: List<ScheduledAlarm>, now: Instant, isSet: (Int) -> Boolean): List<ScheduledAlarm> =
        record.filter { it.disturb.at.isAfter(now) && !isSet(it.requestCode) }
}
