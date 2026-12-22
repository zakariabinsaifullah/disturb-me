package com.devzakaria.disturbme.feature.rules.editor

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material3.Checkbox
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import com.devzakaria.disturbme.core.designsystem.component.DmBottomSheet
import com.devzakaria.disturbme.core.designsystem.component.DmButton
import com.devzakaria.disturbme.core.designsystem.component.DmChip
import com.devzakaria.disturbme.core.model.AppCategory
import com.devzakaria.disturbme.core.model.AppPresets
import com.devzakaria.disturbme.core.ui.SectionHeader
import com.devzakaria.disturbme.feature.rules.R

/** P6.10: popular apps first (only those installed), then every launchable app, searchable, with icons. */
@Composable
internal fun AppPickerSheet(
    state: EditorUiState,
    selected: List<String>,
    onToggle: (String) -> Unit,
    onSetMany: (packages: List<String>, chosen: Boolean) -> Unit,
    onDismiss: () -> Unit,
) {
    var query by rememberSaveable { mutableStateOf("") }
    val q = query.trim()
    fun List<AppChoice>.matching() = if (q.isEmpty()) this else filter { it.label.contains(q, ignoreCase = true) }
    val popular = state.popular.matching()
    val all = state.apps.matching()
    DmBottomSheet(onDismissRequest = onDismiss) {
        Text(
            stringResource(R.string.picker_title),
            style = MaterialTheme.typography.headlineSmall,
            modifier = Modifier.padding(horizontal = 24.dp),
        )
        OutlinedTextField(
            value = query,
            onValueChange = { query = it },
            placeholder = { Text(stringResource(R.string.picker_search)) },
            singleLine = true,
            modifier = Modifier.fillMaxWidth().padding(horizontal = 24.dp, vertical = 12.dp),
        )
        if (q.isEmpty()) GroupShortcuts(state.popular, selected, onSetMany)
        LazyColumn(Modifier.heightIn(max = 520.dp).padding(horizontal = 16.dp)) {
            if (popular.isNotEmpty()) {
                item { SectionHeader(stringResource(R.string.picker_popular), Modifier.padding(8.dp)) }
                items(popular, key = { "p" + it.packageName }) { AppRow(it, it.packageName in selected, onToggle) }
            }
            if (all.isNotEmpty()) {
                item { SectionHeader(stringResource(R.string.picker_all), Modifier.padding(8.dp)) }
                items(all, key = { it.packageName }) { AppRow(it, it.packageName in selected, onToggle) }
            }
            if (popular.isEmpty() && all.isEmpty()) {
                item {
                    Text(
                        stringResource(R.string.picker_none),
                        style = MaterialTheme.typography.bodyMedium,
                        modifier = Modifier.padding(16.dp),
                    )
                }
            }
        }
        DmButton(
            stringResource(R.string.settings_done),
            onDismiss,
            Modifier.fillMaxWidth().padding(24.dp),
        )
    }
}

/**
 * P12.8: one tap picks every installed app of a kind ("All social apps"), so a limit can cover a group: the
 * apps share one clock. Tapping again clears them. Only kinds with at least two installed apps are offered.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun GroupShortcuts(
    popular: List<AppChoice>,
    selected: List<String>,
    onSetMany: (List<String>, Boolean) -> Unit,
) {
    val groups = GROUPS.mapNotNull { (category, label) ->
        val installed = popular.filter {
            AppPresets.byPackage(it.packageName)?.category == category
        }.map { it.packageName }
        if (installed.size >= 2) Triple(label, installed, installed.all { it in selected }) else null
    }
    if (groups.isEmpty()) return
    FlowRow(
        Modifier.fillMaxWidth().padding(horizontal = 24.dp).padding(bottom = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        groups.forEach { (label, packages, allChosen) ->
            DmChip(stringResource(label), allChosen, { onSetMany(packages, !allChosen) })
        }
    }
}

private val GROUPS = listOf(
    AppCategory.SOCIAL to R.string.picker_all_social,
    AppCategory.VIDEO to R.string.picker_all_video,
)

@Composable
private fun AppRow(app: AppChoice, checked: Boolean, onToggle: (String) -> Unit) {
    Row(
        Modifier
            .fillMaxWidth()
            .clip(MaterialTheme.shapes.medium)
            .toggleable(checked, role = Role.Checkbox) { onToggle(app.packageName) }
            .padding(horizontal = 8.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Box(Modifier.size(36.dp), contentAlignment = Alignment.Center) {
            AppIcon(app.packageName, 36.dp)
        }
        Text(app.label, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f))
        Checkbox(checked = checked, onCheckedChange = null)
    }
}
