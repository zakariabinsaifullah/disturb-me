package com.devzakaria.disturbme.core.database.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Upsert
import com.devzakaria.disturbme.core.database.entity.DailyUsageEntity
import com.devzakaria.disturbme.core.database.entity.DisturbLogEntity
import com.devzakaria.disturbme.core.database.entity.EmergencyEventEntity
import com.devzakaria.disturbme.core.database.entity.PrayerCheckInEntity
import com.devzakaria.disturbme.core.database.entity.SnoozeEventEntity
import com.devzakaria.disturbme.core.database.entity.UsageSessionEntity
import java.time.Instant
import java.time.LocalDate
import kotlinx.coroutines.flow.Flow

@Dao
interface PrayerCheckInDao {
    @Upsert
    suspend fun upsert(checkIn: PrayerCheckInEntity)

    /** Check-ins between [from] and [to], both inclusive. */
    @Query("SELECT * FROM prayer_checkins WHERE date BETWEEN :from AND :to ORDER BY date, waqt")
    fun observeBetween(from: LocalDate, to: LocalDate): Flow<List<PrayerCheckInEntity>>

    @Query("DELETE FROM prayer_checkins WHERE date = :date AND waqt = :waqt")
    suspend fun delete(date: LocalDate, waqt: String)
}

@Dao
interface UsageDao {
    @Insert
    suspend fun insertSession(session: UsageSessionEntity)

    @Query("SELECT * FROM usage_sessions WHERE `end` > :from AND start < :to ORDER BY start")
    suspend fun sessionsBetween(from: Instant, to: Instant): List<UsageSessionEntity>

    @Upsert
    suspend fun upsertDaily(usage: DailyUsageEntity)

    @Query("SELECT * FROM daily_usage WHERE date = :date AND packageName = :packageName")
    suspend fun daily(date: LocalDate, packageName: String): DailyUsageEntity?

    /** Daily totals between [from] and [to], both inclusive. */
    @Query("SELECT * FROM daily_usage WHERE date BETWEEN :from AND :to ORDER BY date, packageName")
    fun observeDailyBetween(from: LocalDate, to: LocalDate): Flow<List<DailyUsageEntity>>

    @Query("DELETE FROM usage_sessions WHERE `end` < :before")
    suspend fun deleteSessionsBefore(before: Instant)
}

@Dao
interface ActivityDao {
    @Insert
    suspend fun insertEmergency(event: EmergencyEventEntity)

    @Query("SELECT * FROM emergency_events WHERE at >= :from AND at < :to ORDER BY at")
    fun observeEmergencies(from: Instant, to: Instant): Flow<List<EmergencyEventEntity>>

    @Insert
    suspend fun insertSnooze(event: SnoozeEventEntity)

    @Query("SELECT COUNT(*) FROM snooze_events WHERE ruleId = :ruleId AND occurrenceKey = :occurrenceKey")
    suspend fun snoozeCount(ruleId: Long, occurrenceKey: String): Int

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertLog(entry: DisturbLogEntity)

    @Query("SELECT * FROM disturb_log WHERE at >= :from AND at < :to ORDER BY at")
    fun observeLog(from: Instant, to: Instant): Flow<List<DisturbLogEntity>>

    @Query("SELECT COUNT(*) FROM disturb_log")
    fun observeLogCount(): Flow<Int>

    @Query("DELETE FROM disturb_log WHERE at < :before")
    suspend fun deleteLogBefore(before: Instant)
}
