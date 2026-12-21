package com.devzakaria.disturbme.core.database.entity

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import java.time.Instant
import java.time.LocalDate

// Log tables have no foreign key to rules on purpose: stats must survive deleting a rule.

@Entity(tableName = "prayer_checkins", primaryKeys = ["date", "waqt"])
data class PrayerCheckInEntity(val date: LocalDate, val waqt: String, val status: String, val recordedAt: Instant)

@Entity(tableName = "usage_sessions", indices = [Index("packageName", "start")])
data class UsageSessionEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val packageName: String,
    val start: Instant,
    val end: Instant,
)

@Entity(tableName = "daily_usage", primaryKeys = ["date", "packageName"])
data class DailyUsageEntity(val date: LocalDate, val packageName: String, val usedMillis: Long, val opens: Int)

@Entity(tableName = "emergency_events", indices = [Index("at")])
data class EmergencyEventEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val ruleId: Long,
    val at: Instant,
    val reason: String,
    val unlockMinutes: Int,
)

@Entity(tableName = "snooze_events", indices = [Index("ruleId", "occurrenceKey")])
data class SnoozeEventEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val ruleId: Long,
    val occurrenceKey: String,
    val at: Instant,
    val minutes: Int,
)

@Entity(tableName = "disturb_log", indices = [Index("at"), Index("ruleId", "occurrenceKey")])
data class DisturbLogEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val ruleId: Long,
    val at: Instant,
    val type: String,
    val outcome: String,
    val occurrenceKey: String,
)
