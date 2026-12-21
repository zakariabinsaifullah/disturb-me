package com.devzakaria.disturbme.feature.rules

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.devzakaria.disturbme.core.designsystem.component.DmButton
import com.devzakaria.disturbme.core.designsystem.component.DmCard
import com.devzakaria.disturbme.core.designsystem.component.DmSnackbarHost
import com.devzakaria.disturbme.core.designsystem.component.DmSwitch
import com.devzakaria.disturbme.core.designsystem.theme.DmTheme
import com.devzakaria.disturbme.core.model.TriggerKind
import com.devzakaria.disturbme.core.ui.SectionHeader
import com.devzakaria.disturbme.core.ui.StrictnessBadge
import com.devzakaria.disturbme.core.ui.formatTime

@Composable
internal fun RulesRoute(
    onOpenEditor: (RuleEditorRoute) -> Unit,
    modifier: Modifier = Modifier,
    viewModel: RulesViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    var choosingKind by rememberSaveable { mutableStateOf(false) }
    val snackbar = remember { SnackbarHostState() }
    LaunchedEffect(state.openEditor) {
        state.openEditor?.let {
            viewModel.editorOpened()
            onOpenEditor(RuleEditorRoute(ruleId = it))
        }
    }
    val deletedText = state.deleted?.let { stringResource(R.string.deleted_snackbar, it.name) }
    val undo = stringResource(R.string.undo)
    LaunchedEffect(state.deleted) {
        if (deletedText != null) {
            val result = snackbar.showSnackbar(deletedText, actionLabel = undo, duration = SnackbarDuration.Long)
            if (result == SnackbarResult.ActionPerformed) viewModel.undoDelete() else viewModel.deletedShown()
        }
    }
    Box(modifier.fillMaxSize()) {
        RulesScreen(
            state = state,
            onToggle = viewModel::setEnabled,
            onOpen = viewModel::openSettings,
            onCreate = { choosingKind = true },
        )
        DmSnackbarHost(snackbar, Modifier.align(Alignment.BottomCenter).padding(bottom = 80.dp))
    }
    state.guard?.let { RuleGuardDialog(it, viewModel::confirmGuard, viewModel::dismissGuard) }
    if (choosingKind) {
        KindPickerSheet(
            onPick = { kind, name ->
                choosingKind = false
                onOpenEditor(RuleEditorRoute.create(kind, name))
            },
            onDismiss = { choosingKind = false },
        )
    }
}

/** P7 + the start of P8.9: the user's real rules, grouped, with on/off switches that respect strictness. */
@Composable
internal fun RulesScreen(
    state: RulesUiState,
    onToggle: (RuleRow, Boolean) -> Unit,
    onOpen: (RuleRow) -> Unit,
    onCreate: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Box(modifier.fillMaxSize()) {
        if (!state.loading && state.rows.isEmpty()) {
            EmptyRules(onCreate, Modifier.align(Alignment.Center))
            return@Box
        }
        val groups = state.rows.groupBy { it.rule.kind }
        LazyColumn(
            contentPadding = PaddingValues(
                start = DmTheme.spacing.screen,
                end = DmTheme.spacing.screen,
                top = 8.dp,
                bottom = 96.dp,
            ),
            verticalArrangement = Arrangement.spacedBy(DmTheme.spacing.sm),
        ) {
            item {
                Text(
                    stringResource(
                        R.string.rules_on_count,
                        pluralStringResource(R.plurals.rules_count, state.rows.size, state.rows.size),
                        state.rows.count { it.rule.enabled },
                    ),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            TriggerKind.entries.forEach { kind ->
                val rows = groups[kind].orEmpty()
                if (rows.isNotEmpty()) {
                    item(key = "header-$kind") {
                        SectionHeader(stringResource(kind.groupRes), Modifier.padding(top = 8.dp))
                    }
                    items(rows, key = { it.rule.id }) { row ->
                        RuleCard(
                            row = row,
                            summary = ruleSummary(row, state.use24Hour, state.digits),
                            next = row.nextAt?.takeIf { row.rule.enabled }?.let {
                                stringResource(R.string.rules_next_fire, formatTime(it, state.use24Hour, state.digits))
                            },
                            onCheckedChange = { onToggle(row, it) },
                            onClick = { onOpen(row) },
                        )
                    }
                }
            }
        }
        NewRuleButton(onCreate, Modifier.align(Alignment.BottomEnd))
    }
}

/** Always labelled, so TalkBack names it even while it is collapsed to an icon (P10.8). */
@Composable
private fun NewRuleButton(onCreate: () -> Unit, modifier: Modifier = Modifier) {
    val newRule = stringResource(R.string.rules_new)
    ExtendedFloatingActionButton(
        onClick = onCreate,
        icon = { Icon(Icons.Rounded.Add, contentDescription = null) },
        text = { Text(stringResource(R.string.rules_new), style = MaterialTheme.typography.labelLarge) },
        containerColor = MaterialTheme.colorScheme.primary,
        contentColor = MaterialTheme.colorScheme.onPrimary,
        shape = MaterialTheme.shapes.large,
        modifier = modifier
            .padding(DmTheme.spacing.screen)
            .semantics { contentDescription = newRule },
    )
}

@Composable
private fun EmptyRules(onCreate: () -> Unit, modifier: Modifier = Modifier) {
    Column(
        modifier.padding(32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Text(stringResource(R.string.rules_empty_title), style = MaterialTheme.typography.titleLarge)
        Text(
            stringResource(R.string.rules_empty_body),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )
        DmButton(
            stringResource(R.string.rules_create_first),
            onCreate,
            Modifier.padding(top = 12.dp),
            leadingIcon = Icons.Rounded.Add,
        )
    }
}

@Composable
private fun RuleCard(
    row: RuleRow,
    summary: String,
    next: String?,
    onCheckedChange: (Boolean) -> Unit,
    onClick: () -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    val checked = row.rule.enabled
    DmCard(Modifier.fillMaxWidth(), onClick = onClick) {
        Row(verticalAlignment = Alignment.Top, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
            Box(
                Modifier
                    .size(48.dp)
                    .clip(MaterialTheme.shapes.medium)
                    .background(if (checked) colors.primaryContainer else colors.surfaceContainerHigh),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    row.rule.kind.icon,
                    contentDescription = null,
                    tint = if (checked) colors.primary else colors.onSurfaceVariant,
                )
            }
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(row.rule.name, style = MaterialTheme.typography.titleMedium, color = colors.onSurface)
                Text(summary, style = MaterialTheme.typography.bodyMedium, color = colors.onSurfaceVariant)
                next?.let { Text(it, style = MaterialTheme.typography.labelMedium, color = colors.primary) }
                Row(
                    Modifier.padding(top = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    StrictnessBadge(row.rule.strictness)
                    row.rule.disturbTypes.sortedBy { it.ordinal }.forEach {
                        Icon(
                            it.icon,
                            contentDescription = null,
                            tint = colors.onSurfaceVariant,
                            modifier = Modifier.size(18.dp),
                        )
                    }
                    if (row.active && checked) {
                        Text(
                            stringResource(R.string.rules_active_now),
                            style = MaterialTheme.typography.labelMedium,
                            color = colors.primary,
                        )
                    }
                }
            }
            DmSwitch(
                checked = checked,
                onCheckedChange = onCheckedChange,
                modifier = Modifier
                    .testTag("rule_switch_${row.rule.id}")
                    .semantics { contentDescription = row.rule.name },
            )
        }
    }
}
