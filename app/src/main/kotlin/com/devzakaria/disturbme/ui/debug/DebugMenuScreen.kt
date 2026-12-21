package com.devzakaria.disturbme.ui.debug

import android.os.Build
import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.devzakaria.disturbme.BuildConfig
import com.devzakaria.disturbme.R
import com.devzakaria.disturbme.core.designsystem.component.DmButton
import com.devzakaria.disturbme.core.designsystem.component.DmButtonStyle
import com.devzakaria.disturbme.core.designsystem.component.DmCard
import com.devzakaria.disturbme.core.model.Rule
import com.devzakaria.disturbme.core.model.kind
import java.time.ZoneId
import kotlinx.serialization.Serializable

/** Developer tools, only reachable in debug and staging builds (BuildConfig.SHOW_DEBUG_MENU). */
@Serializable
data object DebugMenuRoute

/** Every design-system component on one page (task P1.22). */
@Serializable
data object CatalogRoute

/** A tool in the debug menu and the execution.md task that brings it to life. */
private data class DebugTool(@param:StringRes val title: Int, val task: String)

private val plannedTools = listOf(
    DebugTool(R.string.debug_tool_fake_time, "P4.8"),
    DebugTool(R.string.debug_tool_fake_usage, "P6.3"),
)

@Composable
fun DebugMenuRoute(onOpenCatalog: () -> Unit, viewModel: DebugMenuViewModel = hiltViewModel()) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    DebugMenuScreen(
        state,
        onOpenCatalog = onOpenCatalog,
        onSeed = viewModel::seed,
        onClear = viewModel::clear,
        onResync = viewModel::resync,
        onFire = viewModel::fireNow,
        onAddTestLimit = viewModel::addTestLimit,
    )
}

@Composable
fun DebugMenuScreen(
    state: DebugMenuState,
    onOpenCatalog: () -> Unit,
    onSeed: () -> Unit,
    onClear: () -> Unit,
    modifier: Modifier = Modifier,
    onResync: () -> Unit = {},
    onFire: (Rule) -> Unit = {},
    onAddTestLimit: () -> Unit = {},
) {
    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item { SectionTitle(R.string.debug_section_build) }
        item {
            InfoCard(
                lines = listOf(
                    stringResource(R.string.debug_build_version, BuildConfig.VERSION_NAME, BuildConfig.VERSION_CODE),
                    stringResource(R.string.debug_build_type, BuildConfig.BUILD_TYPE),
                    stringResource(R.string.debug_build_app_id, BuildConfig.APPLICATION_ID),
                    stringResource(R.string.debug_build_android, Build.VERSION.RELEASE, Build.VERSION.SDK_INT),
                    stringResource(R.string.debug_build_device, Build.MANUFACTURER, Build.MODEL),
                ),
            )
        }
        item { SectionTitle(R.string.debug_section_data) }
        item { DataCard(state, onSeed, onClear, onFire) }
        item {
            DmButton(
                stringResource(R.string.debug_add_test_limit),
                onClick = onAddTestLimit,
                style = DmButtonStyle.Outline,
                modifier = Modifier.fillMaxWidth(),
            )
        }
        item { SectionTitle(R.string.debug_section_schedule) }
        item { ScheduleCard(state, onResync) }
        item { SectionTitle(R.string.debug_section_tools) }
        item {
            DmCard(modifier = Modifier.fillMaxWidth(), onClick = onOpenCatalog) {
                Text(stringResource(R.string.debug_tool_components), style = MaterialTheme.typography.bodyLarge)
                Text(
                    stringResource(R.string.debug_tool_components_desc),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        items(plannedTools) { tool ->
            InfoCard(
                lines = listOf(
                    stringResource(tool.title),
                    stringResource(R.string.debug_tool_coming, tool.task),
                ),
            )
        }
    }
}

@Composable
private fun DataCard(state: DebugMenuState, onSeed: () -> Unit, onClear: () -> Unit, onFire: (Rule) -> Unit) {
    DmCard(modifier = Modifier.fillMaxWidth()) {
        Text(
            stringResource(R.string.debug_data_counts, state.rules.size, state.logEntries),
            style = MaterialTheme.typography.bodyLarge,
        )
        state.rules.forEach { rule ->
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    stringResource(
                        if (rule.enabled) R.string.debug_data_rule_on else R.string.debug_data_rule_off,
                        rule.name,
                        rule.trigger.kind.name,
                        rule.strictness.name,
                    ),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.weight(1f),
                )
                DmButton(stringResource(R.string.debug_fire_now), onClick = {
                    onFire(rule)
                }, style = DmButtonStyle.Text)
            }
        }
        Row(Modifier.padding(top = 12.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            DmButton(
                stringResource(R.string.debug_data_seed),
                onClick = onSeed,
                enabled = !state.busy,
                style = DmButtonStyle.Tonal,
            )
            DmButton(
                stringResource(R.string.debug_data_clear),
                onClick = onClear,
                enabled = !state.busy,
                style = DmButtonStyle.Outline,
            )
        }
    }
}

@Composable
private fun ScheduleCard(state: DebugMenuState, onResync: () -> Unit) {
    val zone = ZoneId.systemDefault()
    DmCard(modifier = Modifier.fillMaxWidth()) {
        Text(
            stringResource(R.string.debug_schedule_count, state.scheduled.size, state.scheduled.count { !it.exact }),
            style = MaterialTheme.typography.bodyLarge,
        )
        state.scheduled.take(MAX_SCHEDULE_ROWS).forEach { a ->
            val time = a.disturb.at.atZone(zone).toLocalDateTime().toString().replace('T', ' ').take(TIMESTAMP_LENGTH)
            Text(
                listOfNotNull(
                    time,
                    a.disturb.type.name.lowercase(),
                    a.disturb.occurrenceKey,
                    "(inexact)".takeIf {
                        !a.exact
                    },
                )
                    .joinToString("  "),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        DmButton(
            stringResource(R.string.debug_schedule_resync),
            onClick = onResync,
            enabled = !state.busy,
            style = DmButtonStyle.Tonal,
            modifier = Modifier.padding(top = 12.dp),
        )
    }
}

private const val MAX_SCHEDULE_ROWS = 12
private const val TIMESTAMP_LENGTH = 16

@Composable
private fun SectionTitle(@StringRes title: Int) {
    Text(
        text = stringResource(title),
        style = MaterialTheme.typography.titleMedium,
        color = MaterialTheme.colorScheme.primary,
        modifier = Modifier.semantics { heading() },
    )
}

@Composable
private fun InfoCard(lines: List<String>) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            lines.forEachIndexed { index, line ->
                Text(
                    text = line,
                    style = if (index == 0) MaterialTheme.typography.bodyLarge else MaterialTheme.typography.bodySmall,
                    color = if (index == 0) {
                        MaterialTheme.colorScheme.onSurface
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    },
                )
            }
        }
    }
}
