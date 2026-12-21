package com.devzakaria.disturbme.feature.rules

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.devzakaria.disturbme.core.designsystem.component.DmButton
import com.devzakaria.disturbme.core.designsystem.component.DmButtonStyle
import com.devzakaria.disturbme.core.designsystem.icon.DmIcons
import com.devzakaria.disturbme.core.i18n.formatCountdown
import com.devzakaria.disturbme.core.model.EditGate
import com.devzakaria.disturbme.core.model.StrictnessPolicy
import com.devzakaria.disturbme.core.ui.currentDigitStyle

/**
 * P7.3 / P7.9: the pause before turning off or changing a rule that is protecting the user right now.
 * "Keep it on" is the main button; the way out unlocks after the wait. Never a dead end: Cancel always works.
 */
@Composable
internal fun RuleGuardDialog(guard: GuardState, onConfirm: () -> Unit, onDismiss: () -> Unit) {
    val name = guard.row.rule.name
    val turningOff = guard.action == GuardAction.TURN_OFF
    AlertDialog(
        onDismissRequest = onDismiss,
        icon = { androidx.compose.material3.Icon(DmIcons.Shield, contentDescription = null) },
        title = {
            Text(
                stringResource(if (turningOff) R.string.guard_off_title else R.string.guard_edit_title, name),
                style = MaterialTheme.typography.headlineSmall,
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(
                    stringResource(if (turningOff) R.string.guard_off_body else R.string.guard_edit_body),
                    style = MaterialTheme.typography.bodyMedium,
                )
                when (val gate = guard.gate) {
                    is EditGate.Wait -> {
                        Text(
                            stringResource(R.string.guard_wait, formatCountdown(gate.secondsLeft, currentDigitStyle())),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.primary,
                        )
                        LinearProgressIndicator(
                            progress = { 1f - gate.secondsLeft.toFloat() / StrictnessPolicy.EDIT_WAIT_SECONDS },
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }

                    EditGate.Locked -> Text(
                        stringResource(R.string.guard_locked),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.error,
                    )

                    EditGate.Allowed -> Unit
                }
            }
        },
        confirmButton = {
            DmButton(
                stringResource(if (turningOff) R.string.guard_keep_on else R.string.guard_cancel),
                onDismiss,
            )
        },
        dismissButton = {
            DmButton(
                stringResource(if (turningOff) R.string.guard_turn_off else R.string.guard_continue),
                onConfirm,
                style = DmButtonStyle.Text,
                enabled = guard.gate == EditGate.Allowed,
            )
        },
        shape = MaterialTheme.shapes.extraLarge,
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
    )
}
