package com.devzakaria.disturbme.core.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Done
import androidx.compose.material.icons.rounded.DoneAll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.devzakaria.disturbme.core.designsystem.component.DmBottomSheet
import com.devzakaria.disturbme.core.designsystem.component.DmButton
import com.devzakaria.disturbme.core.designsystem.component.DmButtonStyle
import com.devzakaria.disturbme.core.designsystem.theme.DmTheme
import com.devzakaria.disturbme.core.model.PrayerStatus
import com.devzakaria.disturbme.core.model.Waqt

/** "Did you pray Asr?": On time / Late / Not prayed, plus Clear when an answer exists. Private, never shared. */
@Composable
fun CheckInSheet(
    waqt: Waqt,
    current: PrayerStatus?,
    onAnswer: (PrayerStatus) -> Unit,
    onClear: () -> Unit,
    onDismiss: () -> Unit,
) {
    DmBottomSheet(onDismissRequest = onDismiss) {
        Column(
            Modifier
                .fillMaxWidth()
                .padding(horizontal = DmTheme.spacing.screen)
                .padding(bottom = DmTheme.spacing.xl),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Text(
                stringResource(R.string.checkin_question, stringResource(waqt.labelRes)),
                style = MaterialTheme.typography.headlineSmall,
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.semantics { heading() },
            )
            Text(
                stringResource(R.string.checkin_private),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            DmButton(stringResource(R.string.checkin_on_time), {
                onAnswer(PrayerStatus.ON_TIME)
            }, Modifier.fillMaxWidth(), leadingIcon = Icons.Rounded.DoneAll)
            DmButton(
                stringResource(R.string.checkin_late),
                { onAnswer(PrayerStatus.LATE) },
                Modifier.fillMaxWidth(),
                style = DmButtonStyle.Tonal,
                leadingIcon = Icons.Rounded.Done,
            )
            DmButton(
                stringResource(R.string.checkin_missed),
                { onAnswer(PrayerStatus.MISSED) },
                Modifier.fillMaxWidth(),
                style = DmButtonStyle.Outline,
                leadingIcon = Icons.Rounded.Close,
            )
            if (current in setOf(PrayerStatus.ON_TIME, PrayerStatus.LATE, PrayerStatus.MISSED)) {
                DmButton(
                    stringResource(R.string.checkin_clear),
                    onClear,
                    Modifier.fillMaxWidth(),
                    style = DmButtonStyle.Text,
                )
            }
        }
    }
}
