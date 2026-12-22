package com.devzakaria.disturbme.feature.rules.editor

import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.annotation.StringRes
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.devzakaria.disturbme.core.designsystem.component.DmButton
import com.devzakaria.disturbme.core.designsystem.component.DmButtonStyle
import com.devzakaria.disturbme.core.designsystem.component.DmCard
import com.devzakaria.disturbme.core.designsystem.component.DmDialog
import com.devzakaria.disturbme.core.designsystem.component.StepProgress
import com.devzakaria.disturbme.core.designsystem.icon.DmIcons
import com.devzakaria.disturbme.core.designsystem.theme.DmTheme
import com.devzakaria.disturbme.core.ui.formatTime
import com.devzakaria.disturbme.feature.rules.KindOptions
import com.devzakaria.disturbme.feature.rules.R
import com.devzakaria.disturbme.feature.rules.RuleRow
import com.devzakaria.disturbme.feature.rules.icon
import com.devzakaria.disturbme.feature.rules.ruleSummary
import java.time.Instant

@Composable
fun RuleEditor(onDone: () -> Unit, viewModel: RuleEditorViewModel = hiltViewModel()) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val context = LocalContext.current
    LaunchedEffect(state.done) { if (state.done) onDone() }
    val overlayMessage = stringResource(R.string.test_needs_overlay)
    LaunchedEffect(state.message) {
        if (state.message == EditorMessage.TEST_NEEDS_OVERLAY) {
            Toast.makeText(context, overlayMessage, Toast.LENGTH_LONG).show()
            viewModel.messageShown()
        }
    }
    // Back steps through the create flow; leaving with unsaved changes asks first (system back, the top-bar
    // arrow and the Back button all come here).
    var confirmDiscard by rememberSaveable { mutableStateOf(false) }
    val leave = {
        when {
            state.isNew && viewModel.back() -> Unit
            state.hasChanges -> confirmDiscard = true
            else -> onDone()
        }
    }
    BackHandler(enabled = !state.done, onBack = leave)
    if (confirmDiscard) {
        DmDialog(
            title = stringResource(R.string.discard_title),
            text = stringResource(R.string.discard_body),
            confirmText = stringResource(R.string.discard_confirm),
            onConfirm = {
                confirmDiscard = false
                onDone()
            },
            onDismissRequest = { confirmDiscard = false },
            dismissText = stringResource(R.string.discard_keep),
            destructive = true,
        )
    }
    val copyName = state.draft?.let { stringResource(R.string.copy_name, it.name) }.orEmpty()
    if (state.choosingKind) {
        KindOptions(viewModel::chooseKind, Modifier.padding(DmTheme.spacing.screen))
        return
    }
    CompositionLocalProvider(LocalAppIcons provides viewModel::iconFor) {
        RuleEditorScreen(
            state = state,
            onChange = viewModel::update,
            onNext = viewModel::next,
            onBack = leave,
            onSave = viewModel::save,
            actions = EditorActions(
                onTest = viewModel::testNow,
                onDuplicate = { viewModel.duplicate(copyName) },
                onPause = viewModel::pauseOneHour,
                onResume = viewModel::resume,
                onDelete = viewModel::delete,
            ),
        )
    }
}

/** What the edit screen can do to a saved rule (P8.12, P8.13). */
data class EditorActions(
    val onTest: () -> Unit = {},
    val onDuplicate: () -> Unit = {},
    val onPause: () -> Unit = {},
    val onResume: () -> Unit = {},
    val onDelete: () -> Unit = {},
)

@Composable
fun RuleEditorScreen(
    state: EditorUiState,
    onChange: ((RuleDraft) -> RuleDraft) -> Unit,
    onNext: () -> Unit,
    onBack: () -> Unit,
    onSave: () -> Unit,
    modifier: Modifier = Modifier,
    actions: EditorActions = EditorActions(),
) {
    val draft = state.draft ?: return
    var pickingApps by rememberSaveable { mutableStateOf(false) }
    val sections: List<Pair<Int, @Composable () -> Unit>> = listOf(
        R.string.step_trigger to { TriggerSection(state, onChange) { pickingApps = true } },
        R.string.step_disturb to { DisturbSection(draft, onChange) },
        R.string.step_strictness to { StrictnessSection(draft, onChange) },
        R.string.step_days to { DaysSection(draft, onChange) },
    )
    Column(modifier.fillMaxSize().imePadding()) {
        Column(
            Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = DmTheme.spacing.screen, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(20.dp),
        ) {
            if (state.isNew) {
                StepProgress(
                    current = state.step + 1,
                    total = EditorUiState.STEPS,
                    title = stringResource(sections[state.step].first),
                )
            }
            PreviewCard(state)
            if (state.isNew) {
                sections[state.step].second()
            } else {
                RuleActions(state.pausedUntil, state, actions)
                sections.forEach { (title, content) ->
                    HorizontalDivider()
                    Text(stringResource(title), style = MaterialTheme.typography.titleLarge)
                    content()
                }
            }
        }
        BottomBar(state, onNext, onBack, onSave)
    }
    if (pickingApps) EditorAppPicker(state, draft, onChange) { pickingApps = false }
}

/** A live look at the rule as it will appear on the list, or what is still missing. */
@Composable
private fun PreviewCard(state: EditorUiState) {
    val draft = state.draft ?: return
    val problem = draft.problems.firstOrNull()
    val shownProblem = problem?.takeIf { state.showProblems }
    DmCard(Modifier.fillMaxWidth(), containerColor = MaterialTheme.colorScheme.primaryContainer) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
            Box(
                Modifier
                    .size(44.dp)
                    .clip(MaterialTheme.shapes.medium)
                    .background(MaterialTheme.colorScheme.surface),
                contentAlignment = Alignment.Center,
            ) {
                Icon(draft.kind.icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
            }
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    stringResource(R.string.editor_preview),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.primary,
                )
                Text(
                    draft.name.ifBlank { "…" },
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                )
                if (problem == null) {
                    val row = RuleRow(draft.toRule(), active = false, appLabels = draft.packages.map(state::label))
                    Text(
                        ruleSummary(row, state.use24Hour, state.digits),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                    )
                } else if (shownProblem != null) {
                    Text(
                        stringResource(shownProblem.messageRes),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.error,
                    )
                } else {
                    Text(
                        stringResource(R.string.editor_preview_pending),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun RuleActions(pausedUntil: Instant?, state: EditorUiState, actions: EditorActions) {
    val paused = pausedUntil?.isAfter(Instant.now()) == true
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        if (paused && pausedUntil != null) {
            Text(
                stringResource(R.string.paused_until, formatTime(pausedUntil, state.use24Hour, state.digits)),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.primary,
            )
        }
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            DmButton(
                stringResource(R.string.action_test),
                actions.onTest,
                style = DmButtonStyle.Tonal,
                leadingIcon = DmIcons.CoverScreen,
            )
            if (paused) {
                DmButton(
                    stringResource(R.string.action_resume),
                    actions.onResume,
                    style = DmButtonStyle.Tonal,
                    leadingIcon = Icons.Rounded.PlayArrow,
                )
            } else {
                DmButton(
                    stringResource(R.string.action_pause),
                    actions.onPause,
                    style = DmButtonStyle.Tonal,
                    leadingIcon = Icons.Rounded.Pause,
                )
            }
            DmButton(
                stringResource(R.string.action_duplicate),
                actions.onDuplicate,
                style = DmButtonStyle.Tonal,
                leadingIcon = Icons.Rounded.ContentCopy,
            )
            DeleteRuleButton(state.draft?.name.orEmpty(), actions.onDelete)
        }
    }
}

/** Out of the Save bar, so it's never tapped by mistake; still confirmed, and undoable from the list. */
@Composable
private fun DeleteRuleButton(name: String, onDelete: () -> Unit) {
    var confirmDelete by rememberSaveable { mutableStateOf(false) }
    DmButton(
        stringResource(R.string.settings_delete),
        { confirmDelete = true },
        style = DmButtonStyle.Text,
        leadingIcon = Icons.Rounded.DeleteOutline,
    )
    if (confirmDelete) {
        DmDialog(
            title = stringResource(R.string.delete_title, name),
            text = stringResource(R.string.delete_body),
            confirmText = stringResource(R.string.delete_confirm),
            onConfirm = {
                confirmDelete = false
                onDelete()
            },
            onDismissRequest = { confirmDelete = false },
            dismissText = stringResource(R.string.guard_cancel),
            destructive = true,
        )
    }
}

@Composable
private fun BottomBar(state: EditorUiState, onNext: () -> Unit, onBack: () -> Unit, onSave: () -> Unit) {
    val draft = state.draft ?: return
    Row(
        Modifier
            .fillMaxWidth()
            .background(MaterialTheme.colorScheme.surfaceContainerLow)
            .padding(horizontal = DmTheme.spacing.screen, vertical = 12.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        val lastStep = state.step == EditorUiState.STEPS - 1
        when {
            state.isNew -> {
                DmButton(stringResource(R.string.editor_back), onBack, Modifier.weight(1f), style = DmButtonStyle.Text)
                DmButton(
                    stringResource(if (lastStep) R.string.editor_create else R.string.editor_next),
                    if (lastStep) onSave else onNext,
                    Modifier.weight(1f),
                )
            }

            else -> DmButton(stringResource(R.string.editor_save), onSave, Modifier.weight(1f))
        }
    }
}

@get:StringRes
private val DraftProblem.messageRes: Int
    get() = when (this) {
        DraftProblem.NO_PRAYERS -> R.string.problem_no_prayers
        DraftProblem.NO_APPS -> R.string.problem_no_apps
        DraftProblem.NO_LIMIT -> R.string.problem_no_limit
        DraftProblem.NO_DISTURB -> R.string.problem_no_disturb
        DraftProblem.NO_ALARM_PRAYERS -> R.string.problem_no_alarm_prayers
        DraftProblem.NO_DAYS -> R.string.problem_no_days
        DraftProblem.NO_NAME -> R.string.problem_no_name
    }

@Composable
private fun EditorAppPicker(
    state: EditorUiState,
    draft: RuleDraft,
    onChange: ((RuleDraft) -> RuleDraft) -> Unit,
    onDismiss: () -> Unit,
) {
    AppPickerSheet(
        state = state,
        selected = draft.packages,
        onToggle = { pkg ->
            onChange { it.copy(packages = if (pkg in it.packages) it.packages - pkg else it.packages + pkg) }
        },
        onSetMany = { pkgs, chosen ->
            onChange { d ->
                d.copy(packages = if (chosen) (d.packages + pkgs).distinct() else d.packages - pkgs.toSet())
            }
        },
        onDismiss = onDismiss,
    )
}
