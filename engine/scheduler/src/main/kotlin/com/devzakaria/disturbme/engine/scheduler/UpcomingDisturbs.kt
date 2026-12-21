package com.devzakaria.disturbme.engine.scheduler

import com.devzakaria.disturbme.core.model.Rule
import com.devzakaria.disturbme.core.model.Trigger
import com.devzakaria.disturbme.engine.prayer.DayPrayerTimes
import com.devzakaria.disturbme.engine.rules.DisturbPlanner
import com.devzakaria.disturbme.engine.rules.Evaluation
import com.devzakaria.disturbme.engine.rules.OccurrenceKey
import com.devzakaria.disturbme.engine.rules.PlannedDisturb
import com.devzakaria.disturbme.engine.rules.RuleEngine
import java.time.Duration
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZonedDateTime
import javax.inject.Inject

/**
 * Every time-based disturb due in the next [HORIZON] (P4.8: 24–48 h ahead, rescheduled at least twice a day).
 * Prayer and schedule rules are planned here; app limits fire from the usage monitor instead (Phase 6).
 * Days and hours the rule is off are skipped now; pauses are checked again when the alarm fires.
 */
class UpcomingDisturbs @Inject constructor(private val planner: DisturbPlanner, private val engine: RuleEngine) {
    fun plan(rules: List<Rule>, now: ZonedDateTime, timesFor: (LocalDate) -> DayPrayerTimes?): List<PlannedDisturb> {
        val until = now.plus(HORIZON).toInstant()
        val dates = (0L..DAYS_AHEAD).map { now.toLocalDate().plusDays(it) }
        return rules.filter { it.enabled }.flatMap { rule ->
            when (val trigger = rule.trigger) {
                is Trigger.Prayer -> dates.flatMap { date ->
                    val times = timesFor(date) ?: return@flatMap emptyList()
                    trigger.waqts.flatMap { waqt ->
                        planner.plan(rule, times[waqt], OccurrenceKey.prayer(date, waqt), waqt)
                    }
                }

                is Trigger.Schedule -> dates.flatMap { date ->
                    // The local clock time, not "midnight + N minutes": those differ on daylight-saving days.
                    val start = date.atTime(LocalTime.ofSecondOfDay(trigger.window.startMinute * SECONDS_PER_MINUTE))
                        .atZone(now.zone)
                        .toInstant()
                    planner.plan(rule, start, OccurrenceKey.schedule(date))
                }

                is Trigger.AppLimit -> emptyList()
            }.filter { d ->
                d.at.isAfter(now.toInstant()) && !d.at.isAfter(until) &&
                    // Judge "is the rule on" at the trigger moment (a step 10 min before Fajr belongs to Fajr's day).
                    engine.evaluate(rule, d.triggerAt.atZone(now.zone)) == Evaluation.Active
            }
        }.sortedBy { it.at }
    }

    companion object {
        val HORIZON: Duration = Duration.ofHours(48)
        private const val DAYS_AHEAD = 2L
    }
}

/** A stable PendingIntent request code: the same disturb always gets the same code, so it is never set twice. */
fun PlannedDisturb.requestCode(): Int = listOf(ruleId, occurrenceKey, type.name, escalationLevel).hashCode()

private const val SECONDS_PER_MINUTE = 60L
