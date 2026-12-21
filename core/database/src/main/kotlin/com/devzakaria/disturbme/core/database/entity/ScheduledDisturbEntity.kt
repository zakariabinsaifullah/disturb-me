package com.devzakaria.disturbme.core.database.entity

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import java.time.Instant

/**
 * One alarm the app has set with AlarmManager. This table is the single source of truth for "what is scheduled"
 * (Android offers no way to list an app's alarms), so the scheduler can cancel exactly what it set.
 */
@Entity(tableName = "scheduled_disturbs", indices = [Index("at"), Index("ruleId", "occurrenceKey")])
data class ScheduledDisturbEntity(
    /** The PendingIntent request code: stable for the same rule, occurrence, type and escalation level. */
    @PrimaryKey val requestCode: Int,
    val ruleId: Long,
    val type: String,
    val at: Instant,
    val occurrenceKey: String,
    val escalationLevel: Int,
    /** The prayer time or schedule start the disturb belongs to. */
    val triggerAt: Instant,
    /** False when the exact-alarm permission is off and an inexact alarm was used instead (P4.10). */
    val exact: Boolean,
)
