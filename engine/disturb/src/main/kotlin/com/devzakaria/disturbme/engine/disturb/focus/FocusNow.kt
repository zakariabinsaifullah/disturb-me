package com.devzakaria.disturbme.engine.disturb.focus

import android.content.Context
import com.devzakaria.disturbme.core.model.ActiveHours
import com.devzakaria.disturbme.core.model.CoverLook
import com.devzakaria.disturbme.core.model.CoverMessage
import com.devzakaria.disturbme.core.model.CoverScreenConfig
import com.devzakaria.disturbme.core.model.DisturbStep
import com.devzakaria.disturbme.core.model.DisturbType
import com.devzakaria.disturbme.core.model.Rule
import com.devzakaria.disturbme.core.model.Strictness
import com.devzakaria.disturbme.core.model.Trigger
import com.devzakaria.disturbme.core.model.time.DmClock
import com.devzakaria.disturbme.engine.disturb.R
import com.devzakaria.disturbme.engine.disturb.cover.CoverController
import com.devzakaria.disturbme.engine.disturb.cover.withAppLocale
import com.devzakaria.disturbme.engine.rules.OccurrenceKey
import com.devzakaria.disturbme.engine.rules.PlannedDisturb
import dagger.hilt.android.qualifiers.ApplicationContext
import java.time.ZonedDateTime
import javax.inject.Inject

/**
 * P12.12 "Focus now": a 30-minute whole-phone focus cover started on the spot (Quick Settings tile). It is not a
 * saved rule: it runs once under [RULE_ID], at Normal strictness, so Emergency, calls and messages still work.
 */
class FocusNow @Inject constructor(
    @param:ApplicationContext private val context: Context,
    private val cover: CoverController,
    private val clock: DmClock,
) {
    /** Whether a "Focus now" cover is on right now. */
    val isRunning: Boolean get() = cover.ui.value?.ruleId == RULE_ID

    /** Starts it. Returns false without "Display over other apps" (the caller sends the user to the app). */
    suspend fun start(): Boolean {
        val now = clock.zonedNow()
        val rule = rule(context.withAppLocale().getString(R.string.focus_now_name), now)
        return cover.start(
            rule,
            PlannedDisturb(
                RULE_ID,
                DisturbType.COVER_SCREEN,
                now.toInstant(),
                OccurrenceKey.schedule(now.toLocalDate()),
            ),
        )
    }

    companion object {
        /** Reserved: saved rules have positive ids. */
        const val RULE_ID = -100L
        const val MINUTES = 30
        private const val MINUTES_PER_DAY = 24 * 60
        private const val MINUTES_PER_HOUR = 60

        /**
         * The one-off rule: a window from now to [MINUTES] later. The window ends on a minute boundary while the
         * cover subtracts the seconds already gone, so it ends one minute later to give the full half hour.
         */
        fun rule(name: String, now: ZonedDateTime): Rule {
            val start = now.hour * MINUTES_PER_HOUR + now.minute
            return Rule(
                id = RULE_ID,
                name = name,
                trigger = Trigger.Schedule(ActiveHours(start, (start + MINUTES + 1) % MINUTES_PER_DAY)),
                steps = listOf(DisturbStep(DisturbType.COVER_SCREEN)),
                strictness = Strictness.NORMAL,
                cover = CoverScreenConfig(
                    durationMinutes = MINUTES,
                    message = CoverMessage.BuiltIn("focus_time"),
                    look = CoverLook.DARK,
                ),
            )
        }
    }
}
