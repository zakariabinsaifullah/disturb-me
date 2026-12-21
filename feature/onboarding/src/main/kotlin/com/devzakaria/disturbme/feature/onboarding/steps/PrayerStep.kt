package com.devzakaria.disturbme.feature.onboarding.steps

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.MyLocation
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.CircularProgressIndicator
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
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import com.devzakaria.disturbme.core.designsystem.component.DmButton
import com.devzakaria.disturbme.core.designsystem.component.DmButtonStyle
import com.devzakaria.disturbme.core.designsystem.component.DmCard
import com.devzakaria.disturbme.core.designsystem.component.DmChip
import com.devzakaria.disturbme.core.designsystem.theme.DmTheme
import com.devzakaria.disturbme.core.model.CalculationMethod
import com.devzakaria.disturbme.core.model.City
import com.devzakaria.disturbme.core.model.Madhab
import com.devzakaria.disturbme.core.model.PrayerLocation
import com.devzakaria.disturbme.core.ui.CitySheet
import com.devzakaria.disturbme.core.ui.MethodSheet
import com.devzakaria.disturbme.core.ui.labelRes
import com.devzakaria.disturbme.feature.onboarding.LocationStatus
import com.devzakaria.disturbme.feature.onboarding.R

/** P3.3: location (one coarse fix) or a city, then the method and Asr school suggested for that country. */
@Composable
internal fun PrayerStep(
    location: PrayerLocation?,
    locationStatus: LocationStatus,
    method: CalculationMethod,
    madhab: Madhab,
    onUseMyLocation: () -> Unit,
    cityQuery: String,
    cityResults: List<City>,
    onCityQuery: (String) -> Unit,
    onPickCity: (City) -> Unit,
    onMethod: (CalculationMethod) -> Unit,
    onMadhab: (Madhab) -> Unit,
    modifier: Modifier = Modifier,
) {
    var showCities by rememberSaveable { mutableStateOf(false) }
    var showMethods by rememberSaveable { mutableStateOf(false) }
    StepScaffold(stringResource(R.string.onb_prayer_title), stringResource(R.string.onb_prayer_subtitle), modifier) {
        if (location == null) {
            DmButton(
                text = stringResource(R.string.onb_use_location),
                onClick = onUseMyLocation,
                style = DmButtonStyle.Primary,
                leadingIcon = Icons.Rounded.MyLocation,
                enabled = locationStatus != LocationStatus.LOCATING,
                modifier = Modifier.fillMaxWidth(),
            )
            DmButton(
                text = stringResource(R.string.onb_choose_city),
                onClick = { showCities = true },
                style = DmButtonStyle.Outline,
                leadingIcon = Icons.Rounded.Search,
                modifier = Modifier.fillMaxWidth(),
            )
            LocationStatusLine(locationStatus)
        } else {
            LocationCard(location, onChange = { showCities = true })
            MethodCard(method, madhab, onOpenMethods = { showMethods = true }, onMadhab = onMadhab)
        }
    }
    if (showCities) {
        CitySheet(
            query = cityQuery,
            results = cityResults,
            onQueryChange = onCityQuery,
            onPick = {
                onPickCity(it)
                showCities = false
            },
            onDismiss = { showCities = false },
        )
    }
    if (showMethods) {
        MethodSheet(
            selected = method,
            onPick = {
                onMethod(it)
                showMethods = false
            },
            onDismiss = { showMethods = false },
        )
    }
}

@Composable
private fun LocationStatusLine(status: LocationStatus) {
    when (status) {
        LocationStatus.LOCATING -> Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            CircularProgressIndicator(Modifier.size(18.dp), strokeWidth = 2.dp)
            Text(stringResource(R.string.onb_locating), style = MaterialTheme.typography.bodyMedium)
        }

        LocationStatus.FAILED -> Text(
            stringResource(R.string.onb_location_failed),
            style = MaterialTheme.typography.bodyMedium,
            color = DmTheme.colors.danger,
        )

        LocationStatus.IDLE -> Unit
    }
}

@Composable
private fun LocationCard(location: PrayerLocation, onChange: () -> Unit) {
    DmCard(Modifier.fillMaxWidth(), containerColor = MaterialTheme.colorScheme.primaryContainer) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Icon(Icons.Rounded.LocationOn, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
            Text(
                location.name.ifEmpty { stringResource(R.string.onb_my_location) },
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onPrimaryContainer,
                modifier = Modifier.weight(1f),
            )
            DmButton(stringResource(R.string.onb_change_city), onClick = onChange, style = DmButtonStyle.Text)
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun MethodCard(
    method: CalculationMethod,
    madhab: Madhab,
    onOpenMethods: () -> Unit,
    onMadhab: (Madhab) -> Unit,
) {
    DmCard(Modifier.fillMaxWidth()) {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Column(
                Modifier
                    .fillMaxWidth()
                    .clickable(role = Role.Button, onClick = onOpenMethods),
            ) {
                Text(
                    stringResource(R.string.onb_method),
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary,
                )
                Text(
                    stringResource(method.labelRes),
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Text(
                    stringResource(R.string.onb_method_hint),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Text(
                stringResource(R.string.onb_madhab),
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.primary,
            )
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Madhab.entries.forEach { m ->
                    DmChip(stringResource(m.labelRes), selected = m == madhab, onClick = { onMadhab(m) })
                }
            }
        }
    }
}
