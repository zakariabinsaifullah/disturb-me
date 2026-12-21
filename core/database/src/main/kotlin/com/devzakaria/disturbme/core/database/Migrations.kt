package com.devzakaria.disturbme.core.database

import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

/** v2 (Phase 4): the scheduled_disturbs table. */
internal val MIGRATION_1_2 = object : Migration(1, 2) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL(
            "CREATE TABLE IF NOT EXISTS `scheduled_disturbs` (" +
                "`requestCode` INTEGER NOT NULL, `ruleId` INTEGER NOT NULL, " +
                "`type` TEXT NOT NULL, `at` INTEGER NOT NULL, `occurrenceKey` TEXT NOT NULL, " +
                "`escalationLevel` INTEGER NOT NULL, `triggerAt` INTEGER NOT NULL, `exact` INTEGER NOT NULL, " +
                "PRIMARY KEY(`requestCode`))",
        )
        db.execSQL("CREATE INDEX IF NOT EXISTS `index_scheduled_disturbs_at` ON `scheduled_disturbs` (`at`)")
        db.execSQL(
            "CREATE INDEX IF NOT EXISTS `index_scheduled_disturbs_ruleId_occurrenceKey` " +
                "ON `scheduled_disturbs` (`ruleId`, `occurrenceKey`)",
        )
    }
}

/** Every migration, in order. Add each new one here and test it in MigrationTest. */
val ALL_MIGRATIONS = arrayOf(MIGRATION_1_2)
