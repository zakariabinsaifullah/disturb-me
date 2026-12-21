package com.devzakaria.disturbme.core.database

import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.devzakaria.disturbme.core.database.entity.DailyUsageEntity
import com.devzakaria.disturbme.core.database.entity.DisturbLogEntity
import com.devzakaria.disturbme.core.database.entity.DisturbStepEntity
import com.devzakaria.disturbme.core.database.entity.PrayerCheckInEntity
import com.devzakaria.disturbme.core.database.entity.RuleEntity
import com.devzakaria.disturbme.core.database.entity.SnoozeEventEntity
import com.google.common.truth.Truth.assertThat
import java.time.Instant
import java.time.LocalDate
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class DaoTest {
    private val db = Room.inMemoryDatabaseBuilder(
        ApplicationProvider.getApplicationContext(),
        DisturbMeDatabase::class.java,
    )
        .allowMainThreadQueries()
        .build()
    private val now = Instant.parse("2026-12-20T10:00:00Z")

    @After
    fun close() = db.close()

    private fun rule(name: String, id: Long = 0) = RuleEntity(
        id = id, name = name, triggerKind = "PRAYER", triggerJson = "{}", strictness = "NORMAL", activeDaysMask = 127,
        activeStartMinute = null, activeEndMinute = null, enabled = true, coverJson = "{}", escalationJson = "[]",
        pausedUntil = null, createdAt = now,
    )

    private fun step(type: String) =
        DisturbStepEntity(ruleId = 0, position = 0, type = type, offsetMinutes = 0, waqt = null)

    @Test
    fun upsertInsertsThenReplacesStepsInOrder() = runTest {
        val dao = db.ruleDao()
        val id = dao.upsert(rule("Salah"), listOf(step("NOTIFICATION"), step("COVER_SCREEN")))
        assertThat(
            dao.get(id)!!.steps.sortedBy {
                it.position
            }.map { it.type },
        ).containsExactly("NOTIFICATION", "COVER_SCREEN").inOrder()

        dao.upsert(rule("Salah 2", id), listOf(step("ALARM")))
        val updated = dao.get(id)!!
        assertThat(updated.rule.name).isEqualTo("Salah 2")
        assertThat(updated.steps.map { it.type }).containsExactly("ALARM")
        assertThat(dao.observeCount().first()).isEqualTo(1)
    }

    @Test
    fun deletingARuleDeletesItsStepsButKeepsLogs() = runTest {
        val id = db.ruleDao().upsert(rule("Salah"), listOf(step("COVER_SCREEN")))
        db.activityDao().insertLog(
            DisturbLogEntity(ruleId = id, at = now, type = "COVER_SCREEN", outcome = "SHOWN", occurrenceKey = "k"),
        )
        db.ruleDao().delete(id)
        assertThat(db.ruleDao().get(id)).isNull()
        assertThat(
            db.query("SELECT COUNT(*) FROM disturb_steps", null).use {
                it.moveToFirst()
                it.getInt(0)
            },
        ).isEqualTo(0)
        assertThat(db.activityDao().observeLogCount().first()).isEqualTo(1)
    }

    @Test
    fun enableAndPause() = runTest {
        val dao = db.ruleDao()
        val id = dao.upsert(rule("Salah"), listOf(step("COVER_SCREEN")))
        dao.setEnabled(id, false)
        dao.setPausedUntil(id, now)
        val r = dao.get(id)!!.rule
        assertThat(r.enabled).isFalse()
        assertThat(r.pausedUntil).isEqualTo(now)
        assertThat(dao.getEnabled()).isEmpty()
    }

    @Test
    fun checkInIsOnePerPrayerPerDay() = runTest {
        val dao = db.prayerCheckInDao()
        val day = LocalDate.of(2026, 12, 20)
        dao.upsert(PrayerCheckInEntity(day, "ASR", "LATE", now))
        dao.upsert(PrayerCheckInEntity(day, "ASR", "ON_TIME", now))
        dao.upsert(PrayerCheckInEntity(day.minusDays(1), "FAJR", "ON_TIME", now))
        assertThat(dao.observeBetween(day, day).first().map { it.status }).containsExactly("ON_TIME")
        assertThat(dao.observeBetween(day.minusDays(1), day).first()).hasSize(2)
    }

    @Test
    fun dailyUsageUpsertsPerAppPerDay() = runTest {
        val dao = db.usageDao()
        val day = LocalDate.of(2026, 12, 20)
        dao.upsertDaily(DailyUsageEntity(day, "com.facebook.katana", 60_000, 1))
        dao.upsertDaily(DailyUsageEntity(day, "com.facebook.katana", 120_000, 2))
        assertThat(dao.daily(day, "com.facebook.katana")!!.usedMillis).isEqualTo(120_000)
    }

    @Test
    fun snoozesAreCountedPerOccurrence() = runTest {
        val dao = db.activityDao()
        dao.insertSnooze(SnoozeEventEntity(ruleId = 1, occurrenceKey = "a", at = now, minutes = 5))
        dao.insertSnooze(SnoozeEventEntity(ruleId = 1, occurrenceKey = "a", at = now, minutes = 5))
        dao.insertSnooze(SnoozeEventEntity(ruleId = 1, occurrenceKey = "b", at = now, minutes = 5))
        assertThat(dao.snoozeCount(1, "a")).isEqualTo(2)
    }
}
