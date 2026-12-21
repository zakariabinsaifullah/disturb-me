package com.devzakaria.disturbme.engine.rules

import com.devzakaria.disturbme.core.model.Rule
import com.devzakaria.disturbme.core.model.Trigger
import java.time.Duration
import java.time.Instant
import java.time.ZonedDateTime

/**
 * Whether a rule is "active" for the edit guard (P7.9): it is protecting the user right now, so loosening it
 * should not be instant on Normal.
 * - Its cover is on screen.
 * - App limit: inside its days and hours (it is always watching then).
 * - Schedule: inside its window.
 * - Prayer: its next disturb is less than [PRAYER_LEAD] away (the reminder is about to come).
 */
object RuleActivity {
    val PRAYER_LEAD: Duration = Duration.ofMinutes(15)

    fun isActive(
        rule: Rule,
        now: ZonedDateTime,
        engineSaysActive: Boolean,
        coveringRuleId: Long?,
        nextFireAt: Instant?,
    ): Boolean = when {
        coveringRuleId == rule.id -> true
        !engineSaysActive -> false
        rule.trigger is Trigger.Prayer -> nextFireAt != null && !nextFireAt.isAfter(now.toInstant().plus(PRAYER_LEAD))
        else -> true
    }
}
