package com.devzakaria.disturbme.engine.rules

import com.devzakaria.disturbme.core.model.DisturbType
import com.devzakaria.disturbme.core.model.Rule
import com.devzakaria.disturbme.core.model.Waqt
import java.time.Instant
import javax.inject.Inject

/** Escalation level used for snoozed disturbs: not part of the plan (resync leaves it alone), never escalates. */
const val SNOOZE_LEVEL = -1

/** One disturb the app should show at [at]. */
data class PlannedDisturb(
    val ruleId: Long,
    val type: DisturbType,
    val at: Instant,
    /** Identifies this firing of the rule, shared by all its steps (for snoozes and the log). */
    val occurrenceKey: String,
    /** Position in the escalation chain; 0 for the rule's own steps. */
    val escalationLevel: Int = 0,
    /** The moment the steps are relative to (the prayer time, the schedule start). */
    val triggerAt: Instant = at,
)

/** Turns a rule's steps into concrete times around a trigger moment. */
class DisturbPlanner @Inject constructor() {
    /**
     * The disturbs for one firing. [triggerAt] is the prayer time, the moment a limit hit, or a schedule start.
     * For prayer rules, pass [waqt] so per-prayer steps (an Alarm only for Fajr) are kept or dropped.
     * Steps at the same time come out in the order gentlest to strongest.
     */
    fun plan(rule: Rule, triggerAt: Instant, occurrenceKey: String, waqt: Waqt? = null): List<PlannedDisturb> =
        rule.steps
            .filter { it.waqt == null || it.waqt == waqt }
            .map { step ->
                PlannedDisturb(
                    ruleId = rule.id,
                    type = step.type,
                    at = triggerAt.plusSeconds(step.offsetMinutes * SECONDS_PER_MINUTE),
                    occurrenceKey = occurrenceKey,
                    triggerAt = triggerAt,
                )
            }
            .distinctBy { it.type to it.at }
            .sortedWith(compareBy<PlannedDisturb> { it.at }.thenBy { it.type.ordinal })

    /**
     * The escalation chain after a disturb was shown at [shownAt] and not acknowledged.
     * Each step counts from the previous one, so (Alarm +2, Cover +5) gives shownAt+2 and shownAt+7 minutes.
     */
    fun escalation(rule: Rule, shownAt: Instant, occurrenceKey: String): List<PlannedDisturb> {
        var at = shownAt
        return rule.escalation.mapIndexed { index, step ->
            at = at.plusSeconds(step.afterMinutes * SECONDS_PER_MINUTE)
            PlannedDisturb(rule.id, step.type, at, occurrenceKey, escalationLevel = index + 1, triggerAt = shownAt)
        }
    }

    private companion object {
        const val SECONDS_PER_MINUTE = 60L
    }
}
