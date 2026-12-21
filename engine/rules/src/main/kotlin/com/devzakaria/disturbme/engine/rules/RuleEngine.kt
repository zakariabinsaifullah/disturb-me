package com.devzakaria.disturbme.engine.rules

import com.devzakaria.disturbme.core.model.Rule
import com.devzakaria.disturbme.core.model.Trigger
import java.time.Instant
import java.time.ZonedDateTime
import javax.inject.Inject

/** Pauses that apply across rules, read from settings. */
data class PauseState(
    /** "Pause all" is on until then. */
    val pauseAllUntil: Instant? = null,
    /** Private prayer pause (no label is ever shown for it). */
    val prayerPauseUntil: Instant? = null,
)

/** Why a rule is not active right now. */
enum class InactiveReason {
    DISABLED,
    PAUSED_ALL,
    RULE_PAUSED,
    PRAYER_PAUSED,
    DAY_OFF,
    OUTSIDE_HOURS,
    OUTSIDE_SCHEDULE,
}

sealed interface Evaluation {
    data object Active : Evaluation

    data class Inactive(val reason: InactiveReason) : Evaluation
}

/**
 * Decides whether a rule applies at a moment. It does not know prayer times or app usage: those come from the
 * prayer engine and the monitor, which ask this engine "may this rule disturb now?".
 *
 * Overnight windows (23:30–06:00) belong to the day they *start*: at 01:00 on Friday, a Thursday-only sleep
 * rule is still active, because its window began on Thursday night.
 */
class RuleEngine @Inject constructor() {
    fun evaluate(rule: Rule, now: ZonedDateTime, pauses: PauseState = PauseState()): Evaluation {
        val instant = now.toInstant()
        val reason = when {
            !rule.enabled -> InactiveReason.DISABLED
            pauses.pauseAllUntil.isAfter(instant) -> InactiveReason.PAUSED_ALL
            rule.pausedUntil.isAfter(instant) -> InactiveReason.RULE_PAUSED
            rule.trigger is Trigger.Prayer && pauses.prayerPauseUntil.isAfter(instant) -> InactiveReason.PRAYER_PAUSED
            else -> timeReason(rule, now)
        }
        return if (reason == null) Evaluation.Active else Evaluation.Inactive(reason)
    }

    fun isActive(rule: Rule, now: ZonedDateTime, pauses: PauseState = PauseState()): Boolean =
        evaluate(rule, now, pauses) == Evaluation.Active

    private fun timeReason(rule: Rule, now: ZonedDateTime): InactiveReason? {
        val time = now.toLocalTime()
        val trigger = rule.trigger
        // A schedule's own window decides both "inside the window" and which day it belongs to.
        val window = (trigger as? Trigger.Schedule)?.window ?: rule.activeHours
        val owningDay = if (window != null && window.isInEarlyMorningTail(time)) {
            now.minusDays(1).dayOfWeek
        } else {
            now.dayOfWeek
        }
        return when {
            owningDay !in rule.activeDays -> InactiveReason.DAY_OFF
            trigger is Trigger.Schedule && time !in trigger.window -> InactiveReason.OUTSIDE_SCHEDULE
            rule.activeHours?.let { time !in it } == true -> InactiveReason.OUTSIDE_HOURS
            else -> null
        }
    }
}

private fun Instant?.isAfter(other: Instant): Boolean = this != null && this.isAfter(other)
