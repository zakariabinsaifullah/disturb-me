package com.devzakaria.disturbme.engine.disturb.cover

import com.devzakaria.disturbme.core.model.Rule
import com.devzakaria.disturbme.core.model.Trigger
import java.time.ZonedDateTime

/** Pure rules for how long a cover lasts, what it covers, and when it steps aside. */
object CoverPlacement {
    private const val MILLIS_PER_MINUTE = 60_000L
    private const val MILLIS_PER_SECOND = 1_000L
    private const val MINUTES_PER_HOUR = 60
    private const val MINUTES_PER_DAY = 24 * 60
    private const val LONG_COVER_MILLIS = 60 * MILLIS_PER_MINUTE

    /**
     * (duration, apps covered). App limit: the cooldown, over the limited apps. Schedule: until the window ends,
     * over its blocked apps (or the whole phone). Prayer: the rule's cover length, whole phone.
     */
    fun shape(rule: Rule, now: ZonedDateTime): Pair<Long, List<String>> = when (val t = rule.trigger) {
        is Trigger.AppLimit -> t.cooldownMinutes * MILLIS_PER_MINUTE to t.packages

        is Trigger.Schedule -> {
            val minuteOfDay = now.hour * MINUTES_PER_HOUR + now.minute
            val left =
                Math.floorMod(t.window.endMinute - minuteOfDay, MINUTES_PER_DAY).takeIf { it > 0 } ?: MINUTES_PER_DAY
            left * MILLIS_PER_MINUTE - now.second * MILLIS_PER_SECOND to t.blockedPackages
        }

        is Trigger.Prayer -> rule.cover.durationMinutes * MILLIS_PER_MINUTE to emptyList()
    }

    /**
     * Emergency follows the rule, except that a cover longer than an hour always has it: the phone is never
     * locked for hours with no way through (Play overlay policy; calls and messages work regardless).
     */
    fun emergencyAvailable(ruleAllows: Boolean, durationMillis: Long): Boolean =
        ruleAllows || durationMillis > LONG_COVER_MILLIS

    /**
     * True when the app in front should be left alone: outside a scoped cover's apps, or the dialer, SMS or an
     * allowed app during a whole-phone cover. Unknown foreground (no usage access): keep covering.
     */
    fun shouldStepAside(session: CoverSession, foreground: String?, alwaysAllowed: () -> Set<String>): Boolean = when {
        foreground == null -> false
        session.scopePackages.isNotEmpty() -> foreground !in session.scopePackages
        else -> foreground in session.allowedPackages || foreground in alwaysAllowed()
    }
}
