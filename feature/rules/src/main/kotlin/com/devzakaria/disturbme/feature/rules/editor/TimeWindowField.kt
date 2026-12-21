package com.devzakaria.disturbme.feature.rules.editor

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TimePicker
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.devzakaria.disturbme.core.designsystem.component.DmButton
import com.devzakaria.disturbme.core.designsystem.component.DmButtonStyle
import com.devzakaria.disturbme.core.i18n.formatTimeOfDay
import com.devzakaria.disturbme.core.ui.currentDigitStyle
import com.devzakaria.disturbme.core.ui.isBangla
import com.devzakaria.disturbme.feature.rules.R
import java.time.LocalTime

/** A focus window's start and end, each opening a clock picker. Overnight windows (23:30–06:00) are fine. */
@Composable
internal fun TimeWindowField(state: EditorUiState, onChange: ((RuleDraft) -> RuleDraft) -> Unit) {
    val d = state.draft ?: return
    var editing by rememberSaveable { mutableStateOf<Boolean?>(null) } // true = start, false = end
    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        TimeButton(R.string.editor_from, d.startMinute, state, Modifier.weight(1f)) { editing = true }
        TimeButton(R.string.editor_to, d.endMinute, state, Modifier.weight(1f)) { editing = false }
    }
    editing?.let { isStart ->
        TimeDialog(
            minute = if (isStart) d.startMinute else d.endMinute,
            use24Hour = state.use24Hour,
            onDismiss = { editing = null },
            onPicked = { m ->
                editing = null
                onChange { if (isStart) it.copy(startMinute = m) else it.copy(endMinute = m) }
            },
        )
    }
}

@Composable
private fun TimeButton(
    @StringRes label: Int,
    minute: Int,
    state: EditorUiState,
    modifier: Modifier,
    onClick: () -> Unit,
) {
    Column(modifier, verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(stringResource(label), style = MaterialTheme.typography.titleSmall)
        DmButton(
            formatTimeOfDay(minute.toTime(), state.use24Hour, currentDigitStyle(state.digits), isBangla()),
            onClick,
            style = DmButtonStyle.Tonal,
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun TimeDialog(minute: Int, use24Hour: Boolean, onDismiss: () -> Unit, onPicked: (Int) -> Unit) {
    val picker = rememberTimePickerState(minute / MINUTES_PER_HOUR, minute % MINUTES_PER_HOUR, use24Hour)
    AlertDialog(
        onDismissRequest = onDismiss,
        text = { TimePicker(picker) },
        confirmButton = {
            DmButton(stringResource(R.string.settings_done), {
                onPicked(picker.hour * MINUTES_PER_HOUR + picker.minute)
            })
        },
        dismissButton = { DmButton(stringResource(R.string.guard_cancel), onDismiss, style = DmButtonStyle.Text) },
    )
}

private fun Int.toTime(): LocalTime = LocalTime.of(this / MINUTES_PER_HOUR, this % MINUTES_PER_HOUR)

private const val MINUTES_PER_HOUR = 60
