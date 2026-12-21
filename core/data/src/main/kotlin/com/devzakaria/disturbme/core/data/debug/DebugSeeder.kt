package com.devzakaria.disturbme.core.data.debug

import com.devzakaria.disturbme.core.data.repository.ActivityRepository
import com.devzakaria.disturbme.core.data.repository.PrayerLogRepository
import com.devzakaria.disturbme.core.data.repository.RuleRepository
import com.devzakaria.disturbme.core.data.repository.UsageRepository
import com.devzakaria.disturbme.core.database.DisturbMeDatabase
import com.devzakaria.disturbme.core.model.ActiveDays
import com.devzakaria.disturbme.core.model.ActiveHours
import com.devzakaria.disturbme.core.model.CoverEndAction
import com.devzakaria.disturbme.core.model.CoverScreenConfig
import com.devzakaria.disturbme.core.model.DisturbLogEntry
import com.devzakaria.disturbme.core.model.DisturbOutcome
import com.devzakaria.disturbme.core.model.DisturbStep
import com.devzakaria.disturbme.core.model.DisturbType
import com.devzakaria.disturbme.core.model.EmergencyEvent
import com.devzakaria.disturbme.core.model.EmergencyReason
import com.devzakaria.disturbme.core.model.EscalationStep
import com.devzakaria.disturbme.core.model.PrayerStatus
import com.devzakaria.disturbme.core.model.Rule
import com.devzakaria.disturbme.core.model.Strictness
import com.devzakaria.disturbme.core.model.Trigger
import com.devzakaria.disturbme.core.model.UsageSession
import com.devzakaria.disturbme.core.model.Waqt
import com.devzakaria.disturbme.core.model.time.DmClock
import java.time.Duration
import javax.inject.Inject
import kotlin.random.Random
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** Fills the database with a believable week of data, for the developer menu (P2.15). Debug use only. */
class DebugSeeder @Inject constructor(
    private val database: DisturbMeDatabase,
    private val rules: RuleRepository,
    private val prayers: PrayerLogRepository,
    private val usage: UsageRepository,
    private val activity: ActivityRepository,
    private val clock: DmClock,
) {
    suspend fun seed() {
        val ids = sampleRules().map { rules.save(it) }
        val today = clock.zonedNow().toLocalDate()
        val random = Random(SEED)
        for (daysAgo in 0L..6L) {
            val date = today.minusDays(daysAgo)
            Waqt.entries.forEach { waqt ->
                val roll = random.nextInt(10)
                val status = when {
                    roll < 7 -> PrayerStatus.ON_TIME
                    roll < 9 -> PrayerStatus.LATE
                    else -> PrayerStatus.MISSED
                }
                // Today only the first three prayers have happened.
                if (daysAgo > 0 || waqt.ordinal < 3) prayers.checkIn(date, waqt, status)
            }
            listOf("com.facebook.katana" to 50, "com.google.android.youtube" to 30, "com.zhiliaoapp.musically" to 25)
                .forEach { (pkg, typicalMinutes) ->
                    val start = date.atTime(SESSION_HOUR + random.nextInt(4), 0).atZone(clock.zone()).toInstant()
                    val minutes = typicalMinutes - daysAgo.toInt() * 3 + random.nextInt(10)
                    usage.recordSession(UsageSession(pkg, start, start.plus(Duration.ofMinutes(minutes.toLong()))))
                }
        }
        val now = clock.now()
        activity.logEmergency(EmergencyEvent(ids[1], now.minus(Duration.ofDays(2)), EmergencyReason.CALL, 5))
        activity.logEmergency(EmergencyEvent(ids[1], now.minus(Duration.ofDays(4)), EmergencyReason.CALL, 5))
        activity.log(
            DisturbLogEntry(
                ids[0],
                now.minus(Duration.ofHours(3)),
                DisturbType.COVER_SCREEN,
                DisturbOutcome.COMPLETED,
                "seed",
            ),
        )
    }

    /** Deletes every rule and every log. Settings are kept. */
    suspend fun clearAll() = withContext(Dispatchers.IO) { database.clearAllTables() }

    private fun sampleRules() = listOf(
        Rule(
            name = "5 waqt Salah",
            trigger = Trigger.Prayer(jumuah = true),
            steps = listOf(
                DisturbStep(DisturbType.NOTIFICATION, offsetMinutes = -15),
                DisturbStep(DisturbType.COVER_SCREEN),
            ),
            strictness = Strictness.NORMAL,
            cover = CoverScreenConfig(durationMinutes = 15, endAction = CoverEndAction.CHECK_IN),
            escalation = listOf(EscalationStep(DisturbType.COVER_SCREEN, afterMinutes = 2)),
        ),
        Rule(
            name = "Facebook and Instagram",
            trigger = Trigger.AppLimit(
                packages = listOf("com.facebook.katana", "com.instagram.android"),
                continuousLimitMinutes = 30,
                dailyLimitMinutes = 60,
            ),
            steps = listOf(DisturbStep(DisturbType.NOTIFICATION, -5), DisturbStep(DisturbType.COVER_SCREEN)),
            strictness = Strictness.EASY,
        ),
        Rule(
            name = "Study time",
            trigger = Trigger.Schedule(window = ActiveHours(20 * 60, 22 * 60)),
            steps = listOf(DisturbStep(DisturbType.COVER_SCREEN)),
            strictness = Strictness.STRICT,
            activeDays = ActiveDays.SAT_TO_THU,
            enabled = false,
        ),
    )

    private companion object {
        const val SEED = 20_261_220
        const val SESSION_HOUR = 13
    }
}
