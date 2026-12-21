package com.devzakaria.disturbme.core.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.devzakaria.disturbme.core.designsystem.component.DmBottomSheet
import com.devzakaria.disturbme.core.designsystem.theme.DmTheme
import com.devzakaria.disturbme.core.model.CalculationMethod
import com.devzakaria.disturbme.core.model.City

/** Search the offline place list (districts, upazilas, world cities). The caller owns the query and results. */
@Composable
fun CitySheet(
    query: String,
    results: List<City>,
    onQueryChange: (String) -> Unit,
    onPick: (City) -> Unit,
    onDismiss: () -> Unit,
) {
    val bangla = LocalConfiguration.current.locales[0].language == "bn"
    DmBottomSheet(onDismissRequest = onDismiss) {
        Column(Modifier.padding(horizontal = DmTheme.spacing.screen)) {
            OutlinedTextField(
                value = query,
                onValueChange = onQueryChange,
                placeholder = { Text(stringResource(R.string.place_search)) },
                leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                singleLine = true,
                shape = MaterialTheme.shapes.medium,
                modifier = Modifier.fillMaxWidth(),
            )
            if (results.isEmpty()) {
                Text(
                    stringResource(R.string.place_none),
                    style = MaterialTheme.typography.bodyMedium,
                    modifier = Modifier.padding(vertical = 24.dp),
                )
            }
            LazyColumn(Modifier.heightIn(max = 440.dp).padding(top = 8.dp)) {
                items(results, key = { it.id }) { city -> CityRow(city, bangla, onPick) }
            }
        }
    }
}

@Composable
private fun CityRow(city: City, bangla: Boolean, onPick: (City) -> Unit) {
    Row(
        Modifier
            .fillMaxWidth()
            .clickable { onPick(city) }
            .padding(vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Text(
                city.name(bangla),
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurface,
            )
            val parent = city.parent(bangla)
            if (parent != null) {
                Text(
                    parent,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        Text(
            city.name(!bangla),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
fun MethodSheet(selected: CalculationMethod, onPick: (CalculationMethod) -> Unit, onDismiss: () -> Unit) {
    DmBottomSheet(onDismissRequest = onDismiss) {
        LazyColumn(Modifier.padding(horizontal = DmTheme.spacing.screen).heightIn(max = 520.dp)) {
            items(CalculationMethod.entries) { m ->
                Text(
                    stringResource(m.labelRes),
                    style = if (m ==
                        selected
                    ) {
                        MaterialTheme.typography.titleMedium
                    } else {
                        MaterialTheme.typography.bodyLarge
                    },
                    color = if (m ==
                        selected
                    ) {
                        MaterialTheme.colorScheme.primary
                    } else {
                        MaterialTheme.colorScheme.onSurface
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onPick(m) }
                        .padding(vertical = 14.dp),
                )
            }
        }
    }
}
