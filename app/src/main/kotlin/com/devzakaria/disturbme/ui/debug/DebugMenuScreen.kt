package com.devzakaria.disturbme.ui.debug

import android.os.Build
import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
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
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.devzakaria.disturbme.BuildConfig
import com.devzakaria.disturbme.R
import kotlinx.serialization.Serializable

/** Developer tools, only reachable in debug and staging builds (BuildConfig.SHOW_DEBUG_MENU). */
@Serializable
data object DebugMenuRoute

/** A tool in the debug menu and the execution.md task that brings it to life. */
private data class DebugTool(@param:StringRes val title: Int, val task: String)

private val plannedTools = listOf(
    DebugTool(R.string.debug_tool_fire_rule, "P2.15"),
    DebugTool(R.string.debug_tool_scheduled_alarms, "P4.8"),
    DebugTool(R.string.debug_tool_fake_time, "P2.7"),
    DebugTool(R.string.debug_tool_fake_usage, "P6.3"),
    DebugTool(R.string.debug_tool_components, "P1.22"),
)

@Composable
fun DebugMenuScreen(modifier: Modifier = Modifier) {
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
        item { SectionTitle(R.string.debug_section_tools) }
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
