package com.devzakaria.disturbme.engine.disturb

import com.devzakaria.disturbme.core.data.repository.ActivityRepository
import com.devzakaria.disturbme.core.model.DisturbLogEntry
import com.devzakaria.disturbme.core.model.DisturbOutcome
import com.devzakaria.disturbme.core.model.Rule
import com.devzakaria.disturbme.core.model.StrictnessPolicy
import com.devzakaria.disturbme.core.model.time.DmClock
import com.devzakaria.disturbme.engine.rules.DisturbScheduler
import com.devzakaria.disturbme.engine.rules.PlannedDisturb
import com.devzakaria.disturbme.engine.rules.SNOOZE_LEVEL
import java.time.Duration
import javax.inject.Inject

/** Snoozes one firing for 5 minutes, as often as the rule's strictness allows. Used by notifications and the Alarm. */
class Snoozer @Inject constructor(
    private val activity: ActivityRepository,
    private val scheduler: DisturbScheduler,
    private val clock: DmClock,
) {
    /** How many more snoozes this firing has. */
    suspend fun snoozesLeft(rule: Rule, occurrenceKey: String): Int =
        (StrictnessPolicy.maxSnoozes(rule.strictness) - activity.snoozeCount(rule.id, occurrenceKey)).coerceAtLeast(0)

    /** Returns false when no snooze is left (the button may be stale: snoozed from elsewhere meanwhile). */
    suspend fun snooze(rule: Rule, disturb: PlannedDisturb): Boolean {
        if (snoozesLeft(rule, disturb.occurrenceKey) == 0) return false
        activity.logSnooze(rule.id, disturb.occurrenceKey, StrictnessPolicy.SNOOZE_MINUTES)
        val again = disturb.copy(
            at = clock.now().plus(Duration.ofMinutes(StrictnessPolicy.SNOOZE_MINUTES.toLong())),
            escalationLevel = SNOOZE_LEVEL,
            triggerAt = disturb.triggerAt,
        )
        scheduler.schedule(listOf(again))
        activity.log(DisturbLogEntry(rule.id, clock.now(), disturb.type, DisturbOutcome.SNOOZED, disturb.occurrenceKey))
        return true
    }
}
