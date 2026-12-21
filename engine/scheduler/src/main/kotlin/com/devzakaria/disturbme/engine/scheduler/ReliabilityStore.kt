package com.devzakaria.disturbme.engine.scheduler

import android.content.Context
import androidx.core.content.edit
import dagger.hilt.android.qualifiers.ApplicationContext
import java.time.Instant
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/** What the watchdog last found, and the last test alarm (P9.2, P9.5). Kept on the phone only. */
data class ReliabilityRecord(
    val lastWatchdogAt: Instant? = null,
    /** Alarms Android had lost at the last check (they were set again). */
    val lastMissing: Int = 0,
    /** Total alarms the watchdog has had to restore, ever. */
    val totalHealed: Int = 0,
    val testScheduledFor: Instant? = null,
    val testFiredAt: Instant? = null,
) {
    /** How late the last test alarm arrived, in seconds; null while waiting or never run. */
    val testDelaySeconds: Long?
        get() = if (testScheduledFor != null && testFiredAt != null) {
            (testFiredAt.epochSecond - testScheduledFor.epochSecond).coerceAtLeast(0)
        } else {
            null
        }

    val testPending: Boolean get() = testScheduledFor != null && testFiredAt == null

    /** The verdict on the last test alarm at [now]. */
    fun testOutcome(now: Instant): TestOutcome {
        val due = testScheduledFor ?: return TestOutcome.NOT_RUN
        val delay = testDelaySeconds
        return when {
            delay != null && delay <= ON_TIME_SECONDS -> TestOutcome.ON_TIME
            delay != null -> TestOutcome.LATE
            now.isAfter(due.plusSeconds(GIVE_UP_SECONDS)) -> TestOutcome.MISSED
            else -> TestOutcome.WAITING
        }
    }

    companion object {
        /** A prayer reminder within a minute of its time counts as on time. */
        const val ON_TIME_SECONDS = 60L

        /** After this long past due, an alarm that never came is reported as missed. */
        const val GIVE_UP_SECONDS = 5 * 60L
    }
}

enum class TestOutcome { NOT_RUN, WAITING, ON_TIME, LATE, MISSED }

@Singleton
class ReliabilityStore @Inject constructor(@param:ApplicationContext context: Context) {
    private val prefs = context.getSharedPreferences("reliability", Context.MODE_PRIVATE)
    private val _record = MutableStateFlow(read())
    val record: StateFlow<ReliabilityRecord> = _record.asStateFlow()

    fun watchdogRan(at: Instant, missing: Int) = write {
        putLong(WATCHDOG_AT, at.toEpochMilli())
        putInt(MISSING, missing)
        putInt(HEALED, prefs.getInt(HEALED, 0) + missing)
    }

    fun testScheduled(at: Instant) = write {
        putLong(TEST_FOR, at.toEpochMilli())
        remove(TEST_FIRED)
    }

    fun testFired(at: Instant) = write { putLong(TEST_FIRED, at.toEpochMilli()) }

    /** Re-reads after another process component (the alarm receiver) wrote. */
    fun refresh() {
        _record.value = read()
    }

    private fun write(block: android.content.SharedPreferences.Editor.() -> Unit) {
        prefs.edit(commit = true, action = block)
        _record.value = read()
    }

    private fun read() = ReliabilityRecord(
        lastWatchdogAt = prefs.instant(WATCHDOG_AT),
        lastMissing = prefs.getInt(MISSING, 0),
        totalHealed = prefs.getInt(HEALED, 0),
        testScheduledFor = prefs.instant(TEST_FOR),
        testFiredAt = prefs.instant(TEST_FIRED),
    )

    private fun android.content.SharedPreferences.instant(key: String) =
        getLong(key, 0L).takeIf { it > 0 }?.let(Instant::ofEpochMilli)

    private companion object {
        const val WATCHDOG_AT = "watchdog_at"
        const val MISSING = "missing"
        const val HEALED = "healed"
        const val TEST_FOR = "test_for"
        const val TEST_FIRED = "test_fired"
    }
}
