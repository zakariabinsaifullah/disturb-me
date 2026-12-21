package com.devzakaria.disturbme.core.database

import androidx.room.Database
import androidx.room.RoomDatabase
import androidx.room.TypeConverters
import com.devzakaria.disturbme.core.database.dao.ActivityDao
import com.devzakaria.disturbme.core.database.dao.PrayerCheckInDao
import com.devzakaria.disturbme.core.database.dao.RuleDao
import com.devzakaria.disturbme.core.database.dao.ScheduleDao
import com.devzakaria.disturbme.core.database.dao.UsageDao
import com.devzakaria.disturbme.core.database.entity.DailyUsageEntity
import com.devzakaria.disturbme.core.database.entity.DisturbLogEntity
import com.devzakaria.disturbme.core.database.entity.DisturbStepEntity
import com.devzakaria.disturbme.core.database.entity.EmergencyEventEntity
import com.devzakaria.disturbme.core.database.entity.PrayerCheckInEntity
import com.devzakaria.disturbme.core.database.entity.RuleEntity
import com.devzakaria.disturbme.core.database.entity.ScheduledDisturbEntity
import com.devzakaria.disturbme.core.database.entity.SnoozeEventEntity
import com.devzakaria.disturbme.core.database.entity.UsageSessionEntity

/**
 * The app's database. Version history (each exported to core/database/schemas):
 * 1 – rules, disturb steps, prayer check-ins, usage, emergency/snooze events, disturb log.
 * 2 – scheduled_disturbs (the alarms the app has set).
 * Every schema change needs a new version, a migration and a migration test.
 */
@Database(
    entities = [
        RuleEntity::class,
        DisturbStepEntity::class,
        PrayerCheckInEntity::class,
        UsageSessionEntity::class,
        DailyUsageEntity::class,
        EmergencyEventEntity::class,
        SnoozeEventEntity::class,
        DisturbLogEntity::class,
        ScheduledDisturbEntity::class,
    ],
    version = 2,
    exportSchema = true,
)
@TypeConverters(Converters::class)
abstract class DisturbMeDatabase : RoomDatabase() {
    abstract fun ruleDao(): RuleDao

    abstract fun prayerCheckInDao(): PrayerCheckInDao

    abstract fun usageDao(): UsageDao

    abstract fun activityDao(): ActivityDao

    abstract fun scheduleDao(): ScheduleDao

    companion object {
        const val NAME = "disturb-me.db"
    }
}
