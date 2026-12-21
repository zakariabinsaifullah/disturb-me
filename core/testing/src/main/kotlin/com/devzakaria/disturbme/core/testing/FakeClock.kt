package com.devzakaria.disturbme.core.testing

import com.devzakaria.disturbme.core.model.time.DmClock
import java.time.Duration
import java.time.Instant
import java.time.LocalDateTime
import java.time.ZoneId

/** A clock tests move by hand. Wall time and elapsed time move together unless [setWallClock] is used. */
class FakeClock(
    private var instant: Instant = Instant.parse("2026-12-20T10:00:00Z"),
    private var zone: ZoneId = ZoneId.of("Asia/Dhaka"),
    private var elapsed: Long = 1_000_000L,
) : DmClock {
    override fun now(): Instant = instant

    override fun zone(): ZoneId = zone

    override fun elapsedRealtimeMillis(): Long = elapsed

    /** Real time passes: both clocks move. */
    fun advance(duration: Duration) {
        instant = instant.plus(duration)
        elapsed += duration.toMillis()
    }

    /** The user changes the phone's clock: only wall time jumps. */
    fun setWallClock(newInstant: Instant) {
        instant = newInstant
    }

    fun setLocal(dateTime: LocalDateTime) {
        instant = dateTime.atZone(zone).toInstant()
    }

    fun setZone(newZone: ZoneId) {
        zone = newZone
    }
}
