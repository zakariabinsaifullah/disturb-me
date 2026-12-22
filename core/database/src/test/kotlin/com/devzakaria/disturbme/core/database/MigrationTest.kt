package com.devzakaria.disturbme.core.database

import androidx.room.testing.MigrationTestHelper
import androidx.test.platform.app.InstrumentationRegistry
import com.google.common.truth.Truth.assertThat
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

/** Checks every exported schema and every migration: data written by an old version must survive. */
@RunWith(RobolectricTestRunner::class)
class MigrationTest {
    @get:Rule
    val helper = MigrationTestHelper(InstrumentationRegistry.getInstrumentation(), DisturbMeDatabase::class.java)

    @Test
    fun version1SchemaCreatesAllTables() {
        helper.createDatabase(NAME, 1).use { db ->
            val tables = db.query("SELECT name FROM sqlite_master WHERE type = 'table'").use { c ->
                buildList { while (c.moveToNext()) add(c.getString(0)) }
            }
            assertThat(tables).containsAtLeast(
                "rules",
                "disturb_steps",
                "prayer_checkins",
                "usage_sessions",
                "daily_usage",
                "emergency_events",
                "snooze_events",
                "disturb_log",
            )
        }
    }

    @Test
    fun migrate1To2KeepsRulesAndAddsSchedule() {
        helper.createDatabase(NAME, 1).use { db ->
            db.execSQL(
                "INSERT INTO rules (id, name, triggerKind, triggerJson, strictness, activeDaysMask, enabled, " +
                    "coverJson, " +
                    "escalationJson, createdAt) VALUES (7, 'Salah', 'PRAYER', '{}', 'NORMAL', 127, 1, '{}', '[]', 0)",
            )
        }
        helper.runMigrationsAndValidate(NAME, 2, true, MIGRATION_1_2).use { db ->
            db.query("SELECT name FROM rules WHERE id = 7").use { c ->
                assertThat(c.moveToFirst()).isTrue()
                assertThat(c.getString(0)).isEqualTo("Salah")
            }
            db.execSQL(
                "INSERT INTO scheduled_disturbs " +
                    "(requestCode, ruleId, type, at, occurrenceKey, escalationLevel, triggerAt, exact) " +
                    "VALUES (1, 7, 'COVER_SCREEN', 0, '2026-12-20/ASR', 0, 0, 1)",
            )
        }
    }

    @Test
    fun migrate2To3GivesOldRulesDefaultAlarmSettings() {
        helper.createDatabase(NAME, 2).use { db ->
            db.execSQL(
                "INSERT INTO rules (id, name, triggerKind, triggerJson, strictness, activeDaysMask, enabled, " +
                    "coverJson, escalationJson, createdAt) " +
                    "VALUES (9, 'Fajr', 'PRAYER', '{}', 'NORMAL', 127, 1, '{}', '[]', 0)",
            )
        }
        helper.runMigrationsAndValidate(NAME, 3, true, MIGRATION_2_3).use { db ->
            db.query("SELECT name, alarmJson FROM rules WHERE id = 9").use { c ->
                assertThat(c.moveToFirst()).isTrue()
                assertThat(c.getString(0)).isEqualTo("Fajr")
                assertThat(c.getString(1)).isEqualTo("{}")
            }
        }
    }

    @Test
    fun migrateAllTheWayFromVersion1() {
        helper.createDatabase(NAME, 1).close()
        helper.runMigrationsAndValidate(NAME, 3, true, *ALL_MIGRATIONS).close()
    }

    private companion object {
        const val NAME = "migration-test.db"
    }
}
