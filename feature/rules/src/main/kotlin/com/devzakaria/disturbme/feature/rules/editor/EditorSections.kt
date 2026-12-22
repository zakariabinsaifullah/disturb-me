package com.devzakaria.disturbme.feature.rules.editor

import androidx.annotation.StringRes
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.unit.dp
import com.devzakaria.disturbme.core.designsystem.component.DmButton
import com.devzakaria.disturbme.core.designsystem.component.DmButtonStyle
import com.devzakaria.disturbme.core.designsystem.component.DmChip
import com.devzakaria.disturbme.core.designsystem.component.DmSwitch
import com.devzakaria.disturbme.core.model.EscalationChoice
import com.devzakaria.disturbme.core.model.Strictness
import com.devzakaria.disturbme.core.model.StrictnessPolicy
import com.devzakaria.disturbme.core.model.TriggerKind
import com.devzakaria.disturbme.core.model.Waqt
import com.devzakaria.disturbme.core.ui.StrictnessBadge
import com.devzakaria.disturbme.core.ui.durationText
import com.devzakaria.disturbme.core.ui.labelRes
import com.devzakaria.disturbme.feature.rules.R
import java.time.DayOfWeek
import java.time.format.TextStyle

// The four parts of a rule (P8.10): when, how it disturbs, how strict, days and name. The create flow shows
// one at a time; the edit screen shows them all.

/** Step 1: when the rule fires. */
@Composable
internal fun TriggerSection(
    state: EditorUiState,
    onChange: ((RuleDraft) -> RuleDraft) -> Unit,
    onPickApps: () -> Unit,
) {
    val d = state.draft ?: return
    Column(verticalArrangement = Arrangement.spacedBy(20.dp)) {
        when (d.kind) {
            TriggerKind.PRAYER -> Labeled(R.string.editor_prayers) {
                Chips {
                    Waqt.entries.forEach { w ->
                        DmChip(stringResource(w.labelRes), w in d.waqts, {
                            onChange { it.copy(waqts = if (w in it.waqts) it.waqts - w else it.waqts + w) }
                        })
                    }
                }
            }

            TriggerKind.APP_LIMIT -> {
                AppsField(state, onPickApps)
                Labeled(R.string.editor_continuous) {
                    Options(CONTINUOUS, d.continuousMinutes, allowOff = true) { m ->
                        onChange { it.copy(continuousMinutes = m) }
                    }
                }
                Labeled(R.string.editor_daily) {
                    Options(DAILY, d.dailyMinutes, allowOff = true) { m -> onChange { it.copy(dailyMinutes = m) } }
                }
                Labeled(R.string.editor_cooldown) {
                    Options(COOLDOWN, d.cooldownMinutes) { m ->
                        onChange {
                            it.copy(
                                cooldownMinutes =
                                    m ?: it.cooldownMinutes,
                            )
                        }
                    }
                }
            }

            TriggerKind.SCHEDULE -> {
                TimeWindowField(state, onChange)
                Column(Modifier.selectableGroup()) {
                    RadioRow(stringResource(R.string.editor_scope_phone), d.packages.isEmpty()) {
                        onChange { it.copy(packages = emptyList()) }
                    }
                    RadioRow(stringResource(R.string.editor_scope_apps), d.packages.isNotEmpty(), onClick = onPickApps)
                }
                if (d.packages.isNotEmpty()) AppsField(state, onPickApps)
            }
        }
    }
}

/** Step 2: how it disturbs: a notification, the Cover screen, an Alarm, and what happens if it's ignored. */
@Composable
internal fun DisturbSection(draft: RuleDraft, onChange: ((RuleDraft) -> RuleDraft) -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
        val notifyBody = when (draft.kind) {
            TriggerKind.PRAYER -> R.string.editor_notification_body_prayer
            TriggerKind.APP_LIMIT -> R.string.editor_notification_body_limit
            TriggerKind.SCHEDULE -> R.string.editor_notification_body_focus
        }
        SwitchRow(R.string.editor_notification, notifyBody, draft.notify) { on -> onChange { it.copy(notify = on) } }
        if (draft.notify && draft.kind == TriggerKind.PRAYER) {
            Labeled(R.string.editor_remind_before) {
                Options(REMIND_BEFORE, draft.remindBeforeMinutes, zeroLabel = R.string.editor_at_time) { m ->
                    onChange { it.copy(remindBeforeMinutes = m ?: 0) }
                }
            }
        }
        SwitchRow(R.string.editor_cover, R.string.editor_cover_body, draft.cover) { on ->
            onChange { it.copy(cover = on) }
        }
        if (draft.cover && draft.kind == TriggerKind.PRAYER) {
            Labeled(R.string.editor_cover_length) {
                Options(COVER_LENGTH, draft.coverMinutes) { m ->
                    onChange { it.copy(coverMinutes = m ?: it.coverMinutes) }
                }
            }
        }
        KindExtras(draft, onChange)
        if (draft.canAlarm) AlarmSection(draft, onChange)
        if (draft.canEscalate) EscalationSection(draft, onChange)
        // An Alarm only in the escalation still needs its sound settings.
        if (draft.rings && !draft.alarm) AlarmSoundOptions(draft, onChange)
    }
}

/** Options only one kind has: the floating timer (P12.9) for app limits, Pomodoro (P12.11) for focus covers. */
@Composable
private fun KindExtras(draft: RuleDraft, onChange: ((RuleDraft) -> RuleDraft) -> Unit) {
    when {
        draft.kind == TriggerKind.APP_LIMIT ->
            SwitchRow(R.string.editor_timer, R.string.editor_timer_body, draft.showTimer) { on ->
                onChange { it.copy(showTimer = on) }
            }

        draft.kind == TriggerKind.SCHEDULE && draft.cover ->
            SwitchRow(R.string.editor_pomodoro, R.string.editor_pomodoro_body, draft.pomodoro) { on ->
                onChange { it.copy(pomodoro = on) }
            }
    }
}

/** Step 4: days and the rule's name. Days start on Saturday, as the week does in Bangladesh. */
@Composable
internal fun DaysSection(draft: RuleDraft, onChange: ((RuleDraft) -> RuleDraft) -> Unit) {
    val locale = LocalConfiguration.current.locales[0]
    Column(verticalArrangement = Arrangement.spacedBy(20.dp)) {
        Labeled(R.string.editor_days) {
            Chips {
                WEEK.forEach { day ->
                    DmChip(day.getDisplayName(TextStyle.SHORT, locale), day in draft.days, {
                        onChange { it.copy(days = it.days.with(day, day !in it.days)) }
                    })
                }
            }
        }
        OutlinedTextField(
            value = draft.name,
            onValueChange = { name -> onChange { it.copy(name = name.take(MAX_NAME)) } },
            label = { Text(stringResource(R.string.editor_name)) },
            singleLine = true,
            keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
            modifier = Modifier.fillMaxWidth(),
        )
    }
}

@Composable
private fun AppsField(state: EditorUiState, onPickApps: () -> Unit) {
    val d = state.draft ?: return
    Labeled(R.string.editor_apps) {
        Chips {
            d.packages.forEach { pkg ->
                Row(
                    Modifier
                        .clip(MaterialTheme.shapes.small)
                        .padding(end = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    AppIcon(pkg, 24.dp)
                    Text(state.label(pkg), style = MaterialTheme.typography.bodyMedium)
                }
            }
        }
        DmButton(
            if (d.packages.isEmpty()) {
                stringResource(R.string.editor_choose_apps)
            } else {
                pluralStringResource(R.plurals.editor_apps_chosen, d.packages.size, d.packages.size)
            },
            onPickApps,
            style = DmButtonStyle.Tonal,
        )
    }
}

@Composable
internal fun Labeled(@StringRes label: Int, content: @Composable () -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(stringResource(label), style = MaterialTheme.typography.titleSmall)
        content()
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun Chips(content: @Composable () -> Unit) {
    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        content()
    }
}

/** Minute choices as chips; [allowOff] adds "Off" (null). */
@Composable
internal fun Options(
    minutes: List<Int>,
    selected: Int?,
    allowOff: Boolean = false,
    @StringRes zeroLabel: Int? = null,
    onSelect: (Int?) -> Unit,
) {
    Chips {
        if (allowOff) DmChip(stringResource(R.string.editor_off), selected == null, { onSelect(null) })
        minutes.forEach { m ->
            val label = if (m == 0 && zeroLabel != null) stringResource(zeroLabel) else durationText(m)
            DmChip(label, selected == m, { onSelect(m) })
        }
    }
}

@Composable
internal fun SwitchRow(
    @StringRes title: Int,
    @StringRes body: Int,
    checked: Boolean,
    enabled: Boolean = true,
    onCheckedChange: (Boolean) -> Unit,
) {
    // The whole row is the switch, so TalkBack reads "Notification, A gentle reminder…, switch, on".
    Row(
        Modifier
            .alpha(if (enabled) 1f else DISABLED_ALPHA)
            .toggleable(checked, enabled = enabled, role = Role.Switch, onValueChange = onCheckedChange),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f).padding(end = 12.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(stringResource(title), style = MaterialTheme.typography.titleMedium)
            Text(
                stringResource(body),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        DmSwitch(checked = checked, onCheckedChange = null, enabled = enabled)
    }
}

@Composable
internal fun RadioRow(text: String, selected: Boolean, enabled: Boolean = true, onClick: () -> Unit) {
    Row(
        Modifier
            .fillMaxWidth()
            .alpha(if (enabled) 1f else DISABLED_ALPHA)
            .selectable(selected, enabled = enabled, role = Role.RadioButton, onClick = onClick)
            .padding(vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        RadioButton(selected = selected, onClick = null, enabled = enabled)
        Text(text, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.padding(start = 12.dp))
    }
}

private val WEEK = listOf(
    DayOfWeek.SATURDAY,
    DayOfWeek.SUNDAY,
    DayOfWeek.MONDAY,
    DayOfWeek.TUESDAY,
    DayOfWeek.WEDNESDAY,
    DayOfWeek.THURSDAY,
    DayOfWeek.FRIDAY,
)
private val CONTINUOUS = listOf(15, 30, 45, 60, 90)
private val DAILY = listOf(30, 60, 90, 120, 180)
private val COOLDOWN = listOf(5, 15, 30, 60)
private val REMIND_BEFORE = listOf(0, 5, 10, 15, 20, 30)
private val COVER_LENGTH = listOf(5, 10, 15, 20, 30)
private const val MAX_NAME = 40
internal const val DISABLED_ALPHA = 0.5f
