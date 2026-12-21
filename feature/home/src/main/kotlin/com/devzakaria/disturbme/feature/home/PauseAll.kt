package com.devzakaria.disturbme.feature.home

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.PauseCircle
import androidx.compose.material.icons.rounded.PlayCircle
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.devzakaria.disturbme.core.designsystem.component.DmButton
import com.devzakaria.disturbme.core.designsystem.component.DmButtonStyle
import com.devzakaria.disturbme.core.designsystem.component.DmCard
import com.devzakaria.disturbme.core.designsystem.icon.DmIcons
import com.devzakaria.disturbme.core.i18n.formatCountdown
import com.devzakaria.disturbme.core.model.EditGate
import com.devzakaria.disturbme.core.model.StrictnessPolicy
import com.devzakaria.disturbme.core.ui.currentDigitStyle
import com.devzakaria.disturbme.core.ui.formatTime

/** P8.5: "Pause all for 1 hour", or how long the pause still lasts with a way to resume. */
@Composable
internal fun PauseAllButton(state: HomeUiState, pause: PauseActions) {
    val until = state.pausedUntil
    if (until == null) {
        DmButton(
            text = stringResource(R.string.home_pause_all),
            onClick = pause.onPause,
            style = DmButtonStyle.Tonal,
            leadingIcon = Icons.Rounded.PauseCircle,
            modifier = Modifier.fillMaxWidth(),
        )
        return
    }
    DmCard(Modifier.fillMaxWidth()) {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text(
                stringResource(R.string.home_paused_until, formatTime(until, state.use24Hour, state.digits)),
                style = MaterialTheme.typography.titleMedium,
            )
            DmButton(
                stringResource(R.string.home_resume),
                pause.onResume,
                Modifier.fillMaxWidth(),
                leadingIcon = Icons.Rounded.PlayCircle,
            )
        }
    }
}

/** P8.8: no rules yet, so the "next disturb" card becomes an invitation to make one. */
@Composable
internal fun EmptyRulesCard(onCreateRule: () -> Unit, primary: Boolean = true) {
    // Secondary to "Choose a place": a plain card, so its tonal button still stands out.
    val colors = MaterialTheme.colorScheme
    val container = if (primary) colors.primaryContainer else colors.surfaceContainerLowest
    DmCard(Modifier.fillMaxWidth(), containerColor = container) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Icon(DmIcons.Shield, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
            Text(stringResource(R.string.home_empty_title), style = MaterialTheme.typography.titleLarge)
            Text(
                stringResource(R.string.home_empty_body),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onPrimaryContainer,
            )
            DmButton(
                stringResource(R.string.home_create_rule),
                onCreateRule,
                style = if (primary) DmButtonStyle.Primary else DmButtonStyle.Tonal,
                leadingIcon = Icons.Rounded.Add,
            )
        }
    }
}

/** The same honest pause as turning off a rule: "Keep going" first, "Pause" after the wait. */
@Composable
internal fun PauseGuardDialog(guard: PauseGuard, onConfirm: () -> Unit, onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        icon = { Icon(DmIcons.Shield, contentDescription = null) },
        title = { Text(stringResource(R.string.home_pause_title), style = MaterialTheme.typography.headlineSmall) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(stringResource(R.string.home_pause_body), style = MaterialTheme.typography.bodyMedium)
                when (val gate = guard.gate) {
                    is EditGate.Wait -> {
                        Text(
                            stringResource(
                                R.string.home_pause_wait,
                                formatCountdown(gate.secondsLeft, currentDigitStyle()),
                            ),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.primary,
                        )
                        LinearProgressIndicator(
                            progress = { 1f - gate.secondsLeft.toFloat() / StrictnessPolicy.EDIT_WAIT_SECONDS },
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }

                    EditGate.Locked -> Text(
                        stringResource(R.string.home_pause_locked),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.error,
                    )

                    EditGate.Allowed -> Unit
                }
            }
        },
        confirmButton = { DmButton(stringResource(R.string.home_pause_keep), onDismiss) },
        dismissButton = {
            DmButton(
                stringResource(R.string.home_pause_confirm),
                onConfirm,
                style = DmButtonStyle.Text,
                enabled = guard.gate == EditGate.Allowed,
            )
        },
        shape = MaterialTheme.shapes.extraLarge,
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
    )
}
