package com.devzakaria.disturbme.engine.disturb

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import androidx.core.app.NotificationManagerCompat
import com.devzakaria.disturbme.core.common.ApplicationScope
import com.devzakaria.disturbme.core.data.repository.ActivityRepository
import com.devzakaria.disturbme.core.data.repository.PrayerLogRepository
import com.devzakaria.disturbme.core.data.repository.RuleRepository
import com.devzakaria.disturbme.core.model.DisturbLogEntry
import com.devzakaria.disturbme.core.model.DisturbOutcome
import com.devzakaria.disturbme.core.model.DisturbType
import com.devzakaria.disturbme.core.model.Rule
import com.devzakaria.disturbme.core.model.StrictnessPolicy
import com.devzakaria.disturbme.core.model.time.DmClock
import com.devzakaria.disturbme.engine.prayer.CheckInPolicy
import com.devzakaria.disturbme.engine.prayer.PrayerTimesRepository
import com.devzakaria.disturbme.engine.rules.DisturbDispatcher
import com.devzakaria.disturbme.engine.rules.DisturbScheduler
import com.devzakaria.disturbme.engine.rules.OccurrenceKey
import com.devzakaria.disturbme.engine.rules.PlannedDisturb
import com.devzakaria.disturbme.engine.rules.SNOOZE_LEVEL
import dagger.hilt.android.AndroidEntryPoint
import java.time.Duration
import javax.inject.Inject
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch

/**
 * Buttons on a disturb notification: "Okay" acknowledges; "I prayed" also checks in (P4.11);
 * "Snooze" shows it again in 5 minutes (as often as the rule's strictness allows).
 */
@AndroidEntryPoint
class DisturbActionReceiver : BroadcastReceiver() {
    @Inject lateinit var rules: RuleRepository

    @Inject lateinit var dispatcher: DisturbDispatcher

    @Inject lateinit var prayerLog: PrayerLogRepository

    @Inject lateinit var prayerTimes: PrayerTimesRepository

    @Inject lateinit var clock: DmClock

    @Inject lateinit var activity: ActivityRepository

    @Inject lateinit var scheduler: DisturbScheduler

    @Inject @ApplicationScope
    lateinit var scope: CoroutineScope

    override fun onReceive(context: Context, intent: Intent) {
        val ruleId = intent.getLongExtra(EXTRA_RULE, -1)
        val key = intent.getStringExtra(EXTRA_KEY) ?: return
        val type = intent.getStringExtra(EXTRA_TYPE)?.let(DisturbType::valueOf) ?: return
        NotificationManagerCompat.from(context).cancel(intent.getIntExtra(EXTRA_NOTIFICATION, 0))
        val pending = goAsync()
        scope.launch {
            try {
                val rule = rules.getRule(ruleId) ?: return@launch
                val disturb = PlannedDisturb(ruleId, type, clock.now(), key)
                when (intent.action) {
                    ACTION_SNOOZE -> snooze(rule, disturb)

                    ACTION_PRAYED -> {
                        checkIn(key)
                        dispatcher.acknowledge(rule, disturb, DisturbOutcome.DISMISSED)
                    }

                    else -> dispatcher.acknowledge(rule, disturb, DisturbOutcome.DISMISSED)
                }
            } finally {
                pending.finish()
            }
        }
    }

    private suspend fun snooze(rule: Rule, disturb: PlannedDisturb) {
        // Checked again here: the button may be stale (snoozed from another notification meanwhile).
        if (!StrictnessPolicy.canSnooze(rule.strictness, activity.snoozeCount(rule.id, disturb.occurrenceKey))) return
        activity.logSnooze(rule.id, disturb.occurrenceKey, StrictnessPolicy.SNOOZE_MINUTES)
        val again = disturb.copy(
            at = clock.now().plus(Duration.ofMinutes(StrictnessPolicy.SNOOZE_MINUTES.toLong())),
            escalationLevel = SNOOZE_LEVEL,
            triggerAt = disturb.at,
        )
        scheduler.schedule(listOf(again))
        activity.log(DisturbLogEntry(rule.id, clock.now(), disturb.type, DisturbOutcome.SNOOZED, disturb.occurrenceKey))
    }

    private suspend fun checkIn(key: String) {
        val waqt = OccurrenceKey.waqt(key)
        val date = OccurrenceKey.date(key)
        // The day's times and the next day's (Isha runs until tomorrow's Fajr).
        val days = date?.let { d ->
            prayerTimes.timesFor(d)?.let { today ->
                prayerTimes.timesFor(d.plusDays(1))?.let {
                    today to
                        it
                }
            }
        }
        if (waqt != null && days != null) {
            val (today, tomorrow) = days
            prayerLog.checkIn(today.date, waqt, CheckInPolicy.statusForPrayedNow(waqt, clock.now(), today, tomorrow))
        }
    }

    companion object {
        const val ACTION_OK = "com.devzakaria.disturbme.action.OK"
        const val ACTION_PRAYED = "com.devzakaria.disturbme.action.PRAYED"
        const val ACTION_SNOOZE = "com.devzakaria.disturbme.action.SNOOZE"
        const val EXTRA_RULE = "rule"
        const val EXTRA_KEY = "key"
        const val EXTRA_TYPE = "type"
        const val EXTRA_NOTIFICATION = "notification"
    }
}
