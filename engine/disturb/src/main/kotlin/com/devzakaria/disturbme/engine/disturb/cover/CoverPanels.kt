package com.devzakaria.disturbme.engine.disturb.cover

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.devzakaria.disturbme.core.designsystem.component.DmButton
import com.devzakaria.disturbme.core.designsystem.component.DmButtonStyle
import com.devzakaria.disturbme.core.i18n.DigitStyle
import com.devzakaria.disturbme.core.i18n.withDigits
import com.devzakaria.disturbme.core.model.EmergencyReason
import com.devzakaria.disturbme.core.model.PrayerStatus
import com.devzakaria.disturbme.core.ui.labelRes
import com.devzakaria.disturbme.engine.disturb.R

// The two panels that replace the countdown: choosing an Emergency reason, and the end-of-cover check-in.

@Composable
internal fun ColumnScope.EmergencyReasons(state: CoverUiState, colors: CoverColors, actions: CoverActions) {
    Spacer(Modifier.weight(1f).height(40.dp))
    Text(
        stringResource(R.string.cover_emergency_title),
        style = MaterialTheme.typography.headlineSmall,
        color = colors.content,
        textAlign = TextAlign.Center,
    )
    Text(
        pluralStringResource(
            R.plurals.cover_emergency_body,
            state.emergencyUnlockMinutes,
            state.emergencyUnlockMinutes,
        ),
        style = MaterialTheme.typography.bodyMedium,
        color = colors.muted,
        textAlign = TextAlign.Center,
        modifier = Modifier.padding(top = 8.dp, bottom = 24.dp),
    )
    val reasons = listOf(
        EmergencyReason.CALL to R.string.cover_reason_call,
        EmergencyReason.NAVIGATION to R.string.cover_reason_navigation,
        EmergencyReason.WORK to R.string.cover_reason_work,
        EmergencyReason.OTHER to R.string.cover_reason_other,
    )
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        reasons.forEach { (reason, label) ->
            DmButton(stringResource(label), {
                actions.onEmergencyReason(reason)
            }, Modifier.fillMaxWidth(), style = DmButtonStyle.Tonal)
        }
        QuietButton(stringResource(R.string.cover_cancel), colors, actions.onCancelEmergency)
    }
    Spacer(Modifier.weight(1f).height(24.dp))
}

@Composable
internal fun ColumnScope.CheckIn(state: CoverUiState, colors: CoverColors, actions: CoverActions) {
    Spacer(Modifier.weight(1f).height(40.dp))
    val waqt = state.waqt
    Text(
        if (waqt !=
            null
        ) {
            stringResource(R.string.cover_checkin_title, stringResource(waqt.labelRes))
        } else {
            stringResource(R.string.cover_finished_title)
        },
        style = MaterialTheme.typography.headlineMedium,
        color = colors.content,
        textAlign = TextAlign.Center,
    )
    Text(
        stringResource(R.string.cover_checkin_body),
        style = MaterialTheme.typography.bodyMedium,
        color = colors.muted,
        textAlign = TextAlign.Center,
        modifier = Modifier.padding(top = 8.dp, bottom = 28.dp),
    )
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        if (waqt != null) {
            DmButton(stringResource(R.string.cover_checkin_on_time), {
                actions.onCheckIn(PrayerStatus.ON_TIME)
            }, Modifier.fillMaxWidth())
            DmButton(
                stringResource(R.string.cover_checkin_late),
                { actions.onCheckIn(PrayerStatus.LATE) },
                Modifier.fillMaxWidth(),
                style = DmButtonStyle.Tonal,
            )
            QuietButton(stringResource(R.string.cover_checkin_not), colors) { actions.onCheckIn(PrayerStatus.MISSED) }
        } else {
            DmButton(stringResource(R.string.cover_done), {
                actions.onCheckIn(PrayerStatus.UNMARKED)
            }, Modifier.fillMaxWidth())
        }
    }
    Spacer(Modifier.weight(1f).height(24.dp))
}

internal fun verseReference(text: CoverText.Ayah, bangla: Boolean, digits: DigitStyle): String {
    val surah = if (bangla) text.verse.surahNameBangla else text.verse.surahNameEnglish
    return "$surah ${"${text.verse.surah}:${text.verse.ayah}".withDigits(digits)}"
}
