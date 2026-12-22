package com.devzakaria.disturbme.engine.disturb

import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.devzakaria.disturbme.core.data.repository.ActivityRepository
import com.devzakaria.disturbme.core.data.repository.RuleRepository
import com.devzakaria.disturbme.core.model.DisturbType
import com.devzakaria.disturbme.core.model.Rule
import com.devzakaria.disturbme.core.model.StrictnessPolicy
import com.devzakaria.disturbme.core.model.Trigger
import com.devzakaria.disturbme.core.model.Waqt
import com.devzakaria.disturbme.core.ui.labelRes
import com.devzakaria.disturbme.engine.disturb.alarm.AlarmController
import com.devzakaria.disturbme.engine.disturb.cover.CoverController
import com.devzakaria.disturbme.engine.rules.DisturbPerformer
import com.devzakaria.disturbme.engine.rules.OccurrenceKey
import com.devzakaria.disturbme.engine.rules.PlannedDisturb
import dagger.hilt.android.qualifiers.ApplicationContext
import java.time.DayOfWeek
import java.time.Duration
import javax.inject.Inject

/**
 * Shows a disturb. Cover screen → the full-screen cover (or a notification if it can't be drawn).
 * Notification → a heads-up notification with Okay / Snooze / I prayed / Open.
 * Alarm → the ringing Alarm screen (or a notification if it can't ring).
 */
class NotificationDisturbPerformer @Inject constructor(
    @param:ApplicationContext private val context: Context,
    private val rules: RuleRepository,
    private val cover: CoverController,
    private val alarm: AlarmController,
    private val activity: ActivityRepository,
) : DisturbPerformer {
    override suspend fun perform(disturb: PlannedDisturb) {
        val rule = rules.getRule(disturb.ruleId) ?: return
        val shown = when (disturb.type) {
            DisturbType.COVER_SCREEN -> cover.start(rule, disturb)
            DisturbType.ALARM -> alarm.start(rule, disturb)
            else -> false
        }
        // A notification, or the fallback when the cover can't be drawn or the alarm can't ring.
        if (!shown) notify(rule, disturb)
    }

    private suspend fun notify(rule: Rule, disturb: PlannedDisturb) {
        val waqt = OccurrenceKey.waqt(disturb.occurrenceKey)
        val (title, body) = when {
            rule.trigger is Trigger.Prayer && waqt != null -> prayerText(
                disturb,
                waqt,
                (rule.trigger as Trigger.Prayer).jumuah,
            )

            rule.trigger is Trigger.AppLimit ->
                context.getString(R.string.notif_limit_title, rule.name) to context.getString(R.string.notif_limit_body)

            else -> context.getString(R.string.notif_schedule_title, rule.name) to
                context.getString(R.string.notif_schedule_body)
        }
        val builder = NotificationCompat.Builder(
            context,
            if (waqt !=
                null
            ) {
                DisturbNotifications.CHANNEL_PRAYER
            } else {
                DisturbNotifications.CHANNEL_FOCUS
            },
        )
            .setSmallIcon(R.drawable.ic_disturb)
            .setContentTitle(title)
            .setContentText(body)
            .setCategory(NotificationCompat.CATEGORY_REMINDER)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setAutoCancel(true)
            .setWhen(disturb.triggerAt.toEpochMilli())
            .setShowWhen(true)
            .setContentIntent(openApp())
            .addAction(0, context.getString(R.string.action_ok), action(disturb, DisturbActionReceiver.ACTION_OK))
        val snoozed = activity.snoozeCount(rule.id, disturb.occurrenceKey)
        if (disturb.type == DisturbType.NOTIFICATION && StrictnessPolicy.canSnooze(rule.strictness, snoozed)) {
            builder.addAction(
                0,
                context.getString(R.string.action_snooze, StrictnessPolicy.SNOOZE_MINUTES),
                action(disturb, DisturbActionReceiver.ACTION_SNOOZE),
            )
        }
        // "I prayed" once the prayer time has come (not 15 minutes early).
        if (waqt != null && !disturb.at.isBefore(disturb.triggerAt)) {
            builder.addAction(
                0,
                context.getString(R.string.action_prayed),
                action(disturb, DisturbActionReceiver.ACTION_PRAYED),
            )
        }
        if (ContextCompat.checkSelfPermission(context, android.Manifest.permission.POST_NOTIFICATIONS) ==
            PackageManager.PERMISSION_GRANTED ||
            android.os.Build.VERSION.SDK_INT < android.os.Build.VERSION_CODES.TIRAMISU
        ) {
            try {
                NotificationManagerCompat.from(context).notify(notificationId(disturb), builder.build())
            } catch (_: SecurityException) {
                // Notifications turned off: the Home warning and health check report it.
            }
        }
    }

    private fun prayerText(disturb: PlannedDisturb, waqt: Waqt, jumuah: Boolean): Pair<String, String> {
        val date = OccurrenceKey.date(disturb.occurrenceKey)
        val isJumuah = jumuah && waqt == Waqt.DHUHR && date?.dayOfWeek == DayOfWeek.FRIDAY
        val name = if (isJumuah) context.getString(R.string.jumuah) else context.getString(waqt.labelRes)
        val minutes = Duration.between(disturb.at, disturb.triggerAt).toMinutes()
        val title = if (minutes > 0) {
            context.resources.getQuantityString(R.plurals.notif_prayer_before, minutes.toInt(), name, minutes.toInt())
        } else {
            context.getString(R.string.notif_prayer_now, name)
        }
        return title to
            context.getString(if (minutes > 0) R.string.notif_prayer_before_body else R.string.notif_prayer_now_body)
    }

    private fun openApp(): PendingIntent? = context.packageManager.getLaunchIntentForPackage(context.packageName)?.let {
        PendingIntent.getActivity(context, 0, it, PendingIntent.FLAG_IMMUTABLE)
    }

    private fun action(disturb: PlannedDisturb, action: String): PendingIntent = PendingIntent.getBroadcast(
        context,
        notificationId(disturb) * HASH_PRIME + action.hashCode(),
        Intent(context, DisturbActionReceiver::class.java)
            .setAction(action)
            .putExtra(DisturbActionReceiver.EXTRA_RULE, disturb.ruleId)
            .putExtra(DisturbActionReceiver.EXTRA_KEY, disturb.occurrenceKey)
            .putExtra(DisturbActionReceiver.EXTRA_TYPE, disturb.type.name)
            .putExtra(DisturbActionReceiver.EXTRA_NOTIFICATION, notificationId(disturb)),
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
    )

    private companion object {
        const val HASH_PRIME = 31
    }

    /** One notification per firing: a later step (or escalation) replaces the earlier one. */
    private fun notificationId(disturb: PlannedDisturb) = (disturb.ruleId to disturb.occurrenceKey).hashCode()
}
