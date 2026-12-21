package com.devzakaria.disturbme.core.model

import java.time.Instant
import java.time.LocalDate

/** "Did you pray?" answer for one prayer on one day. */
data class PrayerCheckIn(val date: LocalDate, val waqt: Waqt, val status: PrayerStatus, val recordedAt: Instant)

/** One continuous stretch of using an app (Phase 6 records these). */
data class UsageSession(val packageName: String, val start: Instant, val end: Instant) {
    val durationMillis: Long get() = end.toEpochMilli() - start.toEpochMilli()
}

/** An app's total for one local day. */
data class DailyUsage(val date: LocalDate, val packageName: String, val usedMillis: Long, val opens: Int)

enum class EmergencyReason { CALL, NAVIGATION, WORK, OTHER }

data class EmergencyEvent(val ruleId: Long, val at: Instant, val reason: EmergencyReason, val unlockMinutes: Int)

/** What happened to one disturb. */
enum class DisturbOutcome {
    SHOWN,
    DISMISSED,
    SNOOZED,

    /** The cover timer ran to the end. */
    COMPLETED,
    EMERGENCY,
    ESCALATED,

    /** Not shown because the rule was paused, off for the day, or similar. */
    SKIPPED,
}

data class DisturbLogEntry(
    val ruleId: Long,
    val at: Instant,
    val type: DisturbType,
    val outcome: DisturbOutcome,
    /** Identifies one firing of a rule, e.g. "2026-12-20/ASR" or "2026-12-20T21:00". */
    val occurrenceKey: String,
)
