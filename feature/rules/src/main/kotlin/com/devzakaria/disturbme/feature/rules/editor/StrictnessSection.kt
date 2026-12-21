package com.devzakaria.disturbme.feature.rules.editor

import androidx.annotation.StringRes
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import com.devzakaria.disturbme.core.model.EscalationChoice
import com.devzakaria.disturbme.core.model.Strictness
import com.devzakaria.disturbme.core.model.StrictnessPolicy
import com.devzakaria.disturbme.core.ui.StrictnessBadge
import com.devzakaria.disturbme.feature.rules.R

/** Step 3: strictness, and the Emergency button when the rule can cover the screen. */
@Composable
internal fun StrictnessSection(draft: RuleDraft, onChange: ((RuleDraft) -> RuleDraft) -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(20.dp)) {
        StrictnessPicker(draft.strictness) { s -> onChange { it.copy(strictness = s) } }
        if (draft.cover || draft.escalation != EscalationChoice.NONE) EmergencySection(draft, onChange)
    }
}

/** P7.1: each level with what it actually does, in plain words. Strict is shown but not yet selectable. */
@Composable
internal fun StrictnessPicker(selected: Strictness, onSelect: (Strictness) -> Unit) {
    Column(Modifier.selectableGroup(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        // Strict arrives in v1.1; until then it isn't offered at all (a choice you can't pick is a dead end).
        StrictnessPolicy.SELECTABLE.forEach { level ->
            val enabled = level in StrictnessPolicy.SELECTABLE
            val isSelected = level == selected
            Surface(
                shape = MaterialTheme.shapes.large,
                color = if (isSelected) {
                    MaterialTheme.colorScheme.primaryContainer
                } else {
                    MaterialTheme.colorScheme.surfaceContainer
                },
                border = if (isSelected) BorderStroke(2.dp, MaterialTheme.colorScheme.primary) else null,
                modifier = Modifier
                    .fillMaxWidth()
                    .alpha(if (enabled) 1f else DISABLED_ALPHA)
                    .selectable(isSelected, enabled = enabled, role = Role.RadioButton) { onSelect(level) },
            ) {
                Row(Modifier.padding(14.dp), verticalAlignment = Alignment.Top) {
                    RadioButton(selected = isSelected, onClick = null, enabled = enabled)
                    Column(Modifier.padding(start = 12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        StrictnessBadge(level)
                        Text(
                            stringResource(level.pointsRes),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
        }
    }
}

/** P7.4 and P7.6: Emergency on or off, and how long its unlock lasts. */
@Composable
private fun EmergencySection(draft: RuleDraft, onChange: ((RuleDraft) -> RuleDraft) -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        SwitchRow(R.string.settings_emergency, R.string.settings_emergency_body, draft.emergencyEnabled) { on ->
            onChange { it.copy(emergencyEnabled = on) }
        }
        if (!draft.emergencyEnabled) {
            Text(
                stringResource(R.string.settings_emergency_long_note),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        if (draft.emergencyEnabled) {
            Labeled(R.string.settings_unlock) {
                Options(StrictnessPolicy.EMERGENCY_UNLOCK_CHOICES, draft.emergencyUnlockMinutes) { m ->
                    onChange { it.copy(emergencyUnlockMinutes = m ?: it.emergencyUnlockMinutes) }
                }
            }
        }
    }
}

/** P7.10: what happens if the first reminder is ignored. The Alarm chain waits for v1.1. */
@Composable
internal fun EscalationSection(draft: RuleDraft, onChange: ((RuleDraft) -> RuleDraft) -> Unit) {
    Labeled(R.string.settings_escalation) {
        Column(Modifier.selectableGroup()) {
            EscalationChoice.entries.forEach { choice ->
                RadioRow(stringResource(choice.labelRes), draft.escalation == choice, enabled = choice.available) {
                    onChange { it.copy(escalation = choice) }
                }
            }
        }
    }
}

@get:StringRes
private val Strictness.pointsRes: Int
    get() = when (this) {
        Strictness.EASY -> R.string.strictness_easy_points
        Strictness.NORMAL -> R.string.strictness_normal_points
        Strictness.STRICT -> R.string.strictness_strict_points
    }

@get:StringRes
private val EscalationChoice.labelRes: Int
    get() = when (this) {
        EscalationChoice.NONE -> R.string.escalation_none
        EscalationChoice.THEN_COVER -> R.string.escalation_cover
        EscalationChoice.THEN_ALARM_THEN_COVER -> R.string.escalation_alarm
    }
