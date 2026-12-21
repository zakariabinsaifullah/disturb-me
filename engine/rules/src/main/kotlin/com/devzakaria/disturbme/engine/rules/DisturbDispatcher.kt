package com.devzakaria.disturbme.engine.rules

import com.devzakaria.disturbme.core.model.DisturbLogEntry
import com.devzakaria.disturbme.core.model.DisturbOutcome
import com.devzakaria.disturbme.core.model.Rule
import com.devzakaria.disturbme.core.model.time.DmClock
import java.time.ZonedDateTime
import javax.inject.Inject

/** Shows a disturb on screen. Implemented by engine:disturb (Notification, Cover screen…) in Phase 5. */
fun interface DisturbPerformer {
    suspend fun perform(disturb: PlannedDisturb)
}

/** Schedules future disturbs (exact alarms in engine:scheduler) and cancels escalations. */
interface DisturbScheduler {
    /** Schedules [disturbs]. Scheduling an escalation again for the same occurrence replaces the old one. */
    suspend fun schedule(disturbs: List<PlannedDisturb>)

    /** Cancels the pending escalation steps (level > 0) of one firing; the rule's own steps stay scheduled. */
    suspend fun cancelEscalation(ruleId: Long, occurrenceKey: String)
}

/** Writes what happened to each disturb, for stats (implemented in core:data). */
fun interface DisturbLogger {
    suspend fun log(entry: DisturbLogEntry)
}

/**
 * Runs one firing of a rule: re-checks the rule is active, shows the disturb, logs it, and arms the escalation
 * chain. If the user acknowledges (taps Okay, checks in, the cover ends), [acknowledge] cancels what is left.
 */
class DisturbDispatcher @Inject constructor(
    private val engine: RuleEngine,
    private val planner: DisturbPlanner,
    private val performer: DisturbPerformer,
    private val scheduler: DisturbScheduler,
    private val logger: DisturbLogger,
    private val clock: DmClock,
) {
    /** Fires [disturb] now. Returns false if the rule turned out to be inactive (paused, day off…). */
    suspend fun fire(rule: Rule, disturb: PlannedDisturb, pauses: PauseState): Boolean {
        val now = clock.zonedNow()
        if (!isActive(rule, disturb, now, pauses)) {
            logger.log(entry(rule, disturb, DisturbOutcome.SKIPPED))
            return false
        }
        performer.perform(disturb)
        logger.log(
            entry(
                rule,
                disturb,
                if (disturb.escalationLevel >
                    0
                ) {
                    DisturbOutcome.ESCALATED
                } else {
                    DisturbOutcome.SHOWN
                },
            ),
        )
        if (startsEscalation(rule, disturb)) {
            scheduler.schedule(planner.escalation(rule, now.toInstant(), disturb.occurrenceKey))
        }
        return true
    }

    /**
     * A follow-up (a snooze or an escalation step) belongs to the firing that started it: a Sunday-only Isha
     * reminder snoozed at 23:58 still shows at 00:03 on Monday. Pauses and switching the rule off still win.
     */
    private fun isActive(rule: Rule, disturb: PlannedDisturb, now: ZonedDateTime, pauses: PauseState): Boolean {
        val evaluation = engine.evaluate(rule, now, pauses)
        if (evaluation == Evaluation.Active) return true
        val outsideTime = (evaluation as Evaluation.Inactive).reason in TIME_REASONS
        return disturb.escalationLevel != 0 &&
            outsideTime &&
            engine.isActive(rule, disturb.triggerAt.atZone(now.zone), pauses)
    }

    /** The user responded: stop escalating and record how. */
    suspend fun acknowledge(rule: Rule, disturb: PlannedDisturb, outcome: DisturbOutcome) {
        scheduler.cancelEscalation(rule.id, disturb.occurrenceKey)
        logger.log(entry(rule, disturb, outcome))
    }

    /**
     * Escalation exists for disturbs the user can ignore. It starts from one of the rule's own steps that is
     * gentler than the chain's first step (a Notification before an Alarm), never from a step in the chain.
     */
    private fun startsEscalation(rule: Rule, disturb: PlannedDisturb): Boolean {
        val first = rule.escalation.firstOrNull() ?: return false
        return disturb.escalationLevel == 0 && disturb.type.ordinal < first.type.ordinal
    }

    private fun entry(rule: Rule, disturb: PlannedDisturb, outcome: DisturbOutcome) = DisturbLogEntry(
        ruleId = rule.id,
        at = clock.now(),
        type = disturb.type,
        outcome = outcome,
        occurrenceKey = disturb.occurrenceKey,
    )
}

private val TIME_REASONS =
    setOf(InactiveReason.DAY_OFF, InactiveReason.OUTSIDE_HOURS, InactiveReason.OUTSIDE_SCHEDULE)
