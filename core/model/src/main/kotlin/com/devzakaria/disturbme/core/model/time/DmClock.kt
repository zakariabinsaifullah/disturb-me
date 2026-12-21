package com.devzakaria.disturbme.core.model.time

import java.time.Instant
import java.time.ZoneId
import java.time.ZonedDateTime

/**
 * The only way app code reads time, so tests can control it.
 *
 * - [now] and [zone] are wall-clock time: use them to *schedule* (prayer at 4:21 PM).
 * - [elapsedRealtimeMillis] only moves forward, even if the user changes the clock: use it to *measure*
 *   running timers, so changing the time cannot end a Cover screen early.
 */
interface DmClock {
    fun now(): Instant

    fun zone(): ZoneId

    fun elapsedRealtimeMillis(): Long

    fun zonedNow(): ZonedDateTime = now().atZone(zone())
}
