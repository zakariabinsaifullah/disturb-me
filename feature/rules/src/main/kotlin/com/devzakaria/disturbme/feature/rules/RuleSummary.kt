package com.devzakaria.disturbme.feature.rules

import androidx.annotation.StringRes
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.MenuBook
import androidx.compose.material.icons.rounded.PhoneAndroid
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import com.devzakaria.disturbme.core.designsystem.icon.DmIcons
import com.devzakaria.disturbme.core.i18n.formatTimeOfDay
import com.devzakaria.disturbme.core.model.DigitPreference
import com.devzakaria.disturbme.core.model.DisturbType
import com.devzakaria.disturbme.core.model.Rule
import com.devzakaria.disturbme.core.model.Trigger
import com.devzakaria.disturbme.core.model.TriggerKind
import com.devzakaria.disturbme.core.model.Waqt
import com.devzakaria.disturbme.core.model.kind
import com.devzakaria.disturbme.core.ui.currentDigitStyle
import com.devzakaria.disturbme.core.ui.durationText
import com.devzakaria.disturbme.core.ui.isBangla
import com.devzakaria.disturbme.core.ui.labelRes
import java.time.LocalTime

@get:StringRes
internal val TriggerKind.groupRes: Int
    get() = when (this) {
        TriggerKind.PRAYER -> R.string.rules_group_prayer
        TriggerKind.APP_LIMIT -> R.string.rules_group_limits
        TriggerKind.SCHEDULE -> R.string.rules_group_focus
    }

internal val TriggerKind.icon: ImageVector
    get() = when (this) {
        TriggerKind.PRAYER -> DmIcons.Mosque
        TriggerKind.APP_LIMIT -> Icons.Rounded.PhoneAndroid
        TriggerKind.SCHEDULE -> Icons.Rounded.MenuBook
    }

internal val DisturbType.icon: ImageVector
    get() = when (this) {
        DisturbType.NOTIFICATION -> DmIcons.Notification
        DisturbType.ALARM -> DmIcons.Alarm
        DisturbType.SCREEN_LOCK -> DmIcons.ScreenLock
        DisturbType.COVER_SCREEN -> DmIcons.CoverScreen
    }

/** One line saying what the rule does: "All 5 prayers · reminder 10 min before", "Facebook · 30 min at a time". */
@Composable
internal fun ruleSummary(row: RuleRow, use24Hour: Boolean, digits: DigitPreference): String =
    when (val t = row.rule.trigger) {
        is Trigger.Prayer -> listOfNotNull(prayersText(t), reminderText(row.rule), alarmText(row.rule))
            .joinToString(" · ")

        is Trigger.AppLimit -> listOfNotNull(
            appsText(row.appLabels),
            t.continuousLimitMinutes?.let { stringResource(R.string.rules_at_a_time, durationText(it)) },
            t.dailyLimitMinutes?.let { stringResource(R.string.rules_per_day, durationText(it)) },
        ).joinToString(" · ")

        is Trigger.Schedule -> {
            val style = currentDigitStyle(digits)
            val bangla = isBangla()
            fun time(m: Int) =
                formatTimeOfDay(LocalTime.of(m / MINUTES_PER_HOUR, m % MINUTES_PER_HOUR), use24Hour, style, bangla)
            val window = stringResource(R.string.rules_window, time(t.window.startMinute), time(t.window.endMinute))
            val scope = if (t.blockedPackages.isEmpty()) {
                stringResource(
                    R.string.rules_whole_phone,
                )
            } else {
                appsText(row.appLabels)
            }
            listOfNotNull(window, scope).joinToString(" · ")
        }
    }

@Composable
private fun prayersText(t: Trigger.Prayer): String = if (t.waqts.size == Waqt.entries.size) {
    stringResource(R.string.rules_all_prayers)
} else {
    Waqt.entries.filter { it in t.waqts }.map { stringResource(it.labelRes) }.joinToString(", ")
}

@Composable
private fun reminderText(rule: Rule): String? {
    val before = rule.steps.filter { it.type == DisturbType.NOTIFICATION && it.offsetMinutes < 0 }
        .maxOfOrNull { -it.offsetMinutes } ?: return null
    return pluralStringResource(R.plurals.rules_reminder_before, before, before)
}

/** "Alarm for Fajr" when only some prayers ring; "Alarm" when they all do. */
@Composable
private fun alarmText(rule: Rule): String? {
    val alarms = rule.steps.filter { it.type == DisturbType.ALARM }
    if (alarms.isEmpty()) return null
    val prayers = (rule.trigger as? Trigger.Prayer)?.waqts.orEmpty()
    val ringing = alarms.flatMap { s -> s.waqt?.let(::listOf) ?: prayers }.toSet()
    return if (ringing.containsAll(prayers)) {
        stringResource(R.string.rules_alarm)
    } else {
        stringResource(
            R.string.rules_alarm_for,
            Waqt.entries.filter {
                it in ringing
            }.map { stringResource(it.labelRes) }.joinToString(", "),
        )
    }
}

@Composable
private fun appsText(labels: List<String>): String? = when {
    labels.isEmpty() -> null
    labels.size <= 2 -> labels.joinToString(", ")
    else -> stringResource(R.string.rules_and_more, labels.take(2).joinToString(", "), labels.size - 2)
}

/** Escalation only makes sense for a rule that starts gently and has no cover of its own (P7.10). */
internal val Rule.canEscalate: Boolean
    get() = DisturbType.NOTIFICATION in disturbTypes && DisturbType.COVER_SCREEN !in disturbTypes

/** The rule's kind, for grouping on the list. */
internal val Rule.kind: TriggerKind get() = trigger.kind

private const val MINUTES_PER_HOUR = 60
