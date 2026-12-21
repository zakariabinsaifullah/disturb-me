package com.devzakaria.disturbme.feature.prayer.settings

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.devzakaria.disturbme.core.designsystem.component.DmButton
import com.devzakaria.disturbme.core.designsystem.component.DmButtonStyle
import com.devzakaria.disturbme.core.designsystem.component.DmCard
import com.devzakaria.disturbme.core.designsystem.component.DmChip
import com.devzakaria.disturbme.core.designsystem.theme.DmTheme
import com.devzakaria.disturbme.core.i18n.withDigits
import com.devzakaria.disturbme.core.model.Madhab
import com.devzakaria.disturbme.core.model.UserSettings
import com.devzakaria.disturbme.core.model.Waqt
import com.devzakaria.disturbme.core.ui.CitySheet
import com.devzakaria.disturbme.core.ui.MethodSheet
import com.devzakaria.disturbme.core.ui.SectionHeader
import com.devzakaria.disturbme.core.ui.currentDigitStyle
import com.devzakaria.disturbme.core.ui.isBangla
import com.devzakaria.disturbme.core.ui.labelRes
import com.devzakaria.disturbme.feature.prayer.R
import com.devzakaria.disturbme.feature.prayer.formatDate
import kotlin.math.abs

private val PauseChoices = listOf(1, 3, 5, 7, 10)

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun PrayerSettingsRoute(viewModel: PrayerSettingsViewModel = hiltViewModel()) {
    val settings by viewModel.state.collectAsStateWithLifecycle()
    val query by viewModel.cityQuery.collectAsStateWithLifecycle()
    val results by viewModel.cityResults.collectAsStateWithLifecycle()
    val s = settings ?: return
    var showCities by rememberSaveable { mutableStateOf(s.prayer.location == null) }
    var showMethods by rememberSaveable { mutableStateOf(false) }
    val bangla = isBangla()
    Column(
        Modifier
            .verticalScroll(rememberScrollState())
            .padding(horizontal = DmTheme.spacing.screen, vertical = DmTheme.spacing.md),
        verticalArrangement = Arrangement.spacedBy(DmTheme.spacing.md),
    ) {
        LocationCard(s, onChange = { showCities = true })
        MethodCard(s, onOpenMethods = { showMethods = true }, onMadhab = viewModel::setMadhab)
        AdjustmentsCard(s, viewModel::adjust)
        HijriCard(s, viewModel::adjustHijri)
        PauseCard(s, viewModel::pausePrayers)
    }
    if (showCities) {
        CitySheet(
            query = query,
            results = results,
            onQueryChange = viewModel::searchCities,
            onPick = {
                viewModel.pickCity(it, bangla)
                showCities = false
            },
            onDismiss = { showCities = false },
        )
    }
    if (showMethods) {
        MethodSheet(
            selected = s.prayer.method,
            onPick = {
                viewModel.setMethod(it)
                showMethods = false
            },
            onDismiss = { showMethods = false },
        )
    }
}

@Composable
private fun LocationCard(s: UserSettings, onChange: () -> Unit) {
    DmCard(Modifier.fillMaxWidth(), containerColor = MaterialTheme.colorScheme.primaryContainer) {
        Text(
            stringResource(R.string.ps_location),
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.primary,
        )
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Icon(Icons.Rounded.LocationOn, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
            Text(
                s.prayer.location?.name?.ifEmpty { null } ?: stringResource(R.string.prayer_my_location),
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onPrimaryContainer,
                modifier = Modifier.weight(1f),
            )
            DmButton(stringResource(R.string.ps_change), onClick = onChange, style = DmButtonStyle.Text)
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun MethodCard(s: UserSettings, onOpenMethods: () -> Unit, onMadhab: (Madhab) -> Unit) {
    DmCard(Modifier.fillMaxWidth()) {
        Column(Modifier.fillMaxWidth().clickable(role = Role.Button, onClick = onOpenMethods)) {
            Text(
                stringResource(R.string.ps_method),
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.primary,
            )
            Text(
                stringResource(s.prayer.method.labelRes),
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface,
            )
        }
        Text(
            stringResource(R.string.ps_madhab),
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.primary,
            modifier = Modifier.padding(top = 12.dp, bottom = 4.dp),
        )
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Madhab.entries.forEach { m ->
                DmChip(stringResource(m.labelRes), selected = m == s.prayer.madhab, onClick = { onMadhab(m) })
            }
        }
    }
}

@Composable
private fun AdjustmentsCard(s: UserSettings, onAdjust: (Waqt, Int) -> Unit) {
    val digits = currentDigitStyle(s.digits)
    DmCard(Modifier.fillMaxWidth()) {
        SectionHeader(stringResource(R.string.ps_adjust_title))
        Text(
            stringResource(R.string.ps_adjust_body),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Waqt.entries.forEach { waqt ->
            val value = s.prayer.adjustments[waqt] ?: 0
            Stepper(
                label = stringResource(waqt.labelRes),
                value = stringResource(R.string.ps_minutes, signed(value).withDigits(digits)),
                onMinus = { onAdjust(waqt, -1) },
                onPlus = { onAdjust(waqt, 1) },
            )
        }
    }
}

@Composable
private fun HijriCard(s: UserSettings, onAdjust: (Int) -> Unit) {
    DmCard(Modifier.fillMaxWidth()) {
        SectionHeader(stringResource(R.string.ps_hijri_title))
        Text(
            stringResource(R.string.ps_hijri_body),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Stepper(
            label = "",
            value = pluralStringResource(
                R.plurals.ps_days,
                abs(s.prayer.hijriAdjustmentDays),
                signed(s.prayer.hijriAdjustmentDays).withDigits(currentDigitStyle(s.digits)),
            ),
            onMinus = { onAdjust(-1) },
            onPlus = { onAdjust(1) },
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun PauseCard(s: UserSettings, onPause: (Int?) -> Unit) {
    val digits = currentDigitStyle(s.digits)
    DmCard(Modifier.fillMaxWidth()) {
        SectionHeader(stringResource(R.string.ps_pause_title))
        Text(
            stringResource(R.string.ps_pause_body),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        val until = s.prayerPauseUntil?.takeIf { it.isAfter(java.time.Instant.now()) }
        if (until != null) {
            Text(
                stringResource(R.string.ps_paused_until, formatDate(until)),
                style = MaterialTheme.typography.titleSmall,
                color = DmTheme.colors.warning,
                modifier = Modifier.padding(top = 8.dp),
            )
            DmButton(stringResource(R.string.ps_resume), onClick = {
                onPause(null)
            }, style = DmButtonStyle.Tonal, modifier = Modifier.padding(top = 8.dp))
        } else {
            FlowRow(Modifier.padding(top = 8.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                PauseChoices.forEach { days ->
                    DmChip(
                        pluralStringResource(
                            R.plurals.ps_pause_days,
                            days,
                            days.toString().withDigits(digits),
                        ),
                        selected = false,
                        onClick = {
                            onPause(days)
                        },
                    )
                }
            }
        }
    }
}

@Composable
private fun Stepper(label: String, value: String, onMinus: () -> Unit, onPlus: () -> Unit) {
    Row(Modifier.fillMaxWidth().padding(top = 8.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(
            label,
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.weight(1f),
        )
        FilledTonalIconButton(onClick = onMinus) {
            Icon(Icons.Rounded.Remove, contentDescription = stringResource(R.string.ps_earlier))
        }
        Text(
            value,
            style = DmTheme.typography.timerSmall.copy(fontSize = MaterialTheme.typography.titleSmall.fontSize),
            textAlign = TextAlign.Center,
            modifier = Modifier.widthIn(min = 84.dp),
        )
        FilledTonalIconButton(onClick = onPlus) {
            Icon(Icons.Rounded.Add, contentDescription = stringResource(R.string.ps_later))
        }
    }
}

private fun signed(value: Int) = if (value > 0) "+$value" else value.toString()
