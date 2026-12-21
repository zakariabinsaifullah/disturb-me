package com.devzakaria.disturbme.core.data

import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.devzakaria.disturbme.core.data.debug.DebugSeeder
import com.devzakaria.disturbme.core.data.repository.DefaultStatsRepository
import com.devzakaria.disturbme.core.data.repository.RoomActivityRepository
import com.devzakaria.disturbme.core.data.repository.RoomPrayerLogRepository
import com.devzakaria.disturbme.core.data.repository.RoomRuleRepository
import com.devzakaria.disturbme.core.data.repository.RoomUsageRepository
import com.devzakaria.disturbme.core.database.DisturbMeDatabase
import com.devzakaria.disturbme.core.model.ActiveHours
import com.devzakaria.disturbme.core.model.CoverEndAction
import com.devzakaria.disturbme.core.model.CoverMessage
import com.devzakaria.disturbme.core.model.CoverScreenConfig
import com.devzakaria.disturbme.core.model.DisturbType
import com.devzakaria.disturbme.core.model.EmergencyEvent
import com.devzakaria.disturbme.core.model.EmergencyReason
import com.devzakaria.disturbme.core.model.EscalationStep
import com.devzakaria.disturbme.core.model.PrayerStatus
import com.devzakaria.disturbme.core.model.Rule
import com.devzakaria.disturbme.core.model.UsageSession
import com.devzakaria.disturbme.core.model.Waqt
import com.devzakaria.disturbme.core.testing.FakeClock
import com.devzakaria.disturbme.core.testing.SampleRules
import com.google.common.truth.Truth.assertThat
import java.time.Duration
import java.time.LocalDate
import java.time.LocalDateTime
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class RepositoryTest {
    private val db = Room.inMemoryDatabaseBuilder(
        ApplicationProvider.getApplicationContext(),
        DisturbMeDatabase::class.java,
    )
        .allowMainThreadQueries()
        .build()
    private val clock = FakeClock()
    private val rules = RoomRuleRepository(db.ruleDao(), clock)
    private val prayers = RoomPrayerLogRepository(db.prayerCheckInDao(), clock)
    private val usage = RoomUsageRepository(db.usageDao(), clock)
    private val activity = RoomActivityRepository(db.activityDao(), clock)
    private val stats = DefaultStatsRepository(usage, prayers, activity, clock)

    @After
    fun close() = db.close()

    @Test
    fun ruleRoundTripsWithEveryField() = runTest {
        val rule = SampleRules.prayer(id = Rule.NEW_ID).copy(
            activeHours = ActiveHours(5 * 60, 23 * 60),
            cover = CoverScreenConfig(
                durationMinutes = 20,
                message = CoverMessage.Custom("পরে ফোন"),
                endAction = CoverEndAction.CHECK_IN,
            ),
            escalation = listOf(EscalationStep(DisturbType.ALARM, 2)),
        )
        val id = rules.save(rule)
        val loaded = rules.getRule(id)!!
        assertThat(loaded).isEqualTo(rule.copy(id = id, createdAt = clock.now()))
        assertThat(rules.observeRules().first()).containsExactly(loaded)
    }

    @Test
    fun savingAgainUpdatesAndKeepsCreationTime() = runTest {
        val id = rules.save(SampleRules.facebook(id = Rule.NEW_ID))
        val created = rules.getRule(id)!!.createdAt
        clock.advance(Duration.ofHours(1))
        rules.save(rules.getRule(id)!!.copy(name = "Facebook only"))
        val updated = rules.getRule(id)!!
        assertThat(updated.name).isEqualTo("Facebook only")
        assertThat(updated.createdAt).isEqualTo(created)
        assertThat(rules.observeCount().first()).isEqualTo(1)
    }

    @Test
    fun usageSessionOverMidnightIsSplitAcrossDays() = runTest {
        val start = LocalDateTime.parse("2026-12-20T23:40").atZone(clock.zone()).toInstant()
        usage.recordSession(UsageSession("com.facebook.katana", start, start.plus(Duration.ofMinutes(30))))
        val days = usage.observeDailyUsage(LocalDate.of(2026, 12, 20), LocalDate.of(2026, 12, 21)).first()
        assertThat(days.map { it.date to it.usedMillis / 60_000 }).containsExactly(
            LocalDate.of(2026, 12, 20) to 20L,
            LocalDate.of(2026, 12, 21) to 10L,
        ).inOrder()
        assertThat(days.map { it.opens }).containsExactly(1, 0).inOrder()
    }

    @Test(expected = IllegalArgumentException::class)
    fun onlyAnswersAreStoredAsCheckIns() = runTest {
        prayers.checkIn(LocalDate.of(2026, 12, 20), Waqt.ASR, PrayerStatus.UPCOMING)
    }

    @Test
    fun weekStatsCompareWithThePreviousWeek() = runTest {
        val today = LocalDate.of(2026, 12, 20)
        fun session(daysAgo: Long, minutes: Long): UsageSession {
            val start = today.minusDays(daysAgo).atTime(14, 0).atZone(clock.zone()).toInstant()
            return UsageSession("com.google.android.youtube", start, start.plus(Duration.ofMinutes(minutes)))
        }
        usage.recordSession(session(0, 30))
        usage.recordSession(session(6, 20))
        usage.recordSession(session(8, 90)) // previous week
        prayers.checkIn(today, Waqt.FAJR, PrayerStatus.ON_TIME)
        prayers.checkIn(today, Waqt.DHUHR, PrayerStatus.LATE)
        prayers.checkIn(today.minusDays(9), Waqt.ASR, PrayerStatus.MISSED) // outside the week
        activity.logEmergency(EmergencyEvent(1, clock.now(), EmergencyReason.CALL, 5))

        val week = stats.observeWeek(today).first()
        assertThat(week.days).hasSize(7)
        assertThat(week.days.first().date).isEqualTo(today.minusDays(6))
        assertThat(week.totalMillis).isEqualTo(Duration.ofMinutes(50).toMillis())
        assertThat(week.previousWeekMillis).isEqualTo(Duration.ofMinutes(90).toMillis())
        assertThat(week.prayers.onTime).isEqualTo(1)
        assertThat(week.prayers.onTimeRate).isEqualTo(0.5f)
        assertThat(week.emergencyUses).isEqualTo(1)
        assertThat(week.emergencyReasons).containsExactly(EmergencyReason.CALL, 1)
        // 90 min the week before, 50 this week: 40 min saved, 44% less.
        assertThat(week.timeSavedMillis).isEqualTo(Duration.ofMinutes(40).toMillis())
        assertThat(week.changeVsLastWeek!!).isWithin(0.01f).of(-0.444f)
        val youtube = week.apps.single()
        assertThat(youtube.todayMillis).isEqualTo(Duration.ofMinutes(30).toMillis())
        assertThat(youtube.weekMillis).isEqualTo(Duration.ofMinutes(50).toMillis())
        assertThat(youtube.previousWeekMillis).isEqualTo(Duration.ofMinutes(90).toMillis())
    }

    @Test
    fun noPreviousWeekMeansNoTimeSavedClaim() = runTest {
        val week = stats.observeWeek(LocalDate.of(2026, 12, 20)).first()
        assertThat(week.timeSavedMillis).isNull()
        assertThat(week.changeVsLastWeek).isNull()
    }

    @Test
    fun seederFillsAndClears() = runTest {
        val seeder = DebugSeeder(db, rules, prayers, usage, activity, clock)
        seeder.seed()
        assertThat(rules.observeCount().first()).isEqualTo(3)
        assertThat(stats.observeWeek(clock.zonedNow().toLocalDate()).first().prayers.answered).isEqualTo(33)
        db.clearAllTables()
        assertThat(rules.observeCount().first()).isEqualTo(0)
    }
}

@RunWith(RobolectricTestRunner::class)
class CityRepositoryTest {
    @Test
    fun bundledPlacesLoadAndSearch() = runTest {
        val repo = com.devzakaria.disturbme.core.data.repository.AssetCityRepository(
            ApplicationProvider.getApplicationContext(),
            kotlinx.coroutines.Dispatchers.Unconfined,
        )
        val index = repo.index()
        val kinds = index.all.groupingBy { it.kind }.eachCount()
        assertThat(kinds[com.devzakaria.disturbme.core.model.PlaceKind.DISTRICT]).isEqualTo(64)
        assertThat(kinds[com.devzakaria.disturbme.core.model.PlaceKind.UPAZILA]).isEqualTo(495)
        assertThat(index.search("Dhaka").first().kind).isEqualTo(com.devzakaria.disturbme.core.model.PlaceKind.DISTRICT)
        assertThat(index.search("সাভার").map { it.parentEnglish }).contains("Dhaka")
        assertThat(index.nearest(51.51, -0.13).first.english).isEqualTo("London")
    }
}
