package com.devzakaria.disturbme.feature.onboarding.permission

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import com.devzakaria.disturbme.core.common.permission.PermissionChecker
import com.devzakaria.disturbme.core.data.repository.RuleRepository
import com.devzakaria.disturbme.core.data.repository.SettingsRepository
import com.devzakaria.disturbme.core.designsystem.theme.DmTheme
import com.devzakaria.disturbme.core.model.AppPermission
import com.devzakaria.disturbme.core.model.PermissionRequirements
import com.devzakaria.disturbme.feature.onboarding.PermissionItem
import com.devzakaria.disturbme.feature.onboarding.R
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn

/** The permissions screen outside onboarding (opened from the Home warning, later from Settings). */
@HiltViewModel
class PermissionHubViewModel @Inject constructor(
    settings: SettingsRepository,
    rules: RuleRepository,
    private val checker: PermissionChecker,
) : ViewModel() {
    private val granted = MutableStateFlow(checker.granted())

    /** Everything the user's goals and rules need, in the usual order. */
    val items: StateFlow<List<PermissionItem>> = combine(settings.settings, rules.observeRules(), granted) { s, r, g ->
        val needed = PermissionRequirements.forGoals(s.goals).toSet() + PermissionRequirements.forRules(r)
        AppPermission.entries.filter { it in needed }.map { PermissionItem(it, it in g) }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_MS), emptyList())

    fun refresh() {
        granted.value = checker.granted()
    }

    fun settingsIntents(permission: AppPermission) = checker.settingsIntents(permission)

    fun isRuntimePrompt(permission: AppPermission) = checker.isRuntimePrompt(permission)

    private companion object {
        const val STOP_MS = 5_000L
    }
}

@Composable
internal fun PermissionHubRoute(viewModel: PermissionHubViewModel = hiltViewModel()) {
    val items by viewModel.items.collectAsStateWithLifecycle()
    LifecycleResumeEffect(Unit) {
        viewModel.refresh()
        onPauseOrDispose { }
    }
    val requester =
        rememberPermissionRequester(viewModel::settingsIntents, viewModel::isRuntimePrompt, viewModel::refresh)
    Column(
        Modifier
            .verticalScroll(rememberScrollState())
            .padding(horizontal = DmTheme.spacing.screen, vertical = DmTheme.spacing.md),
    ) {
        Text(
            stringResource(R.string.onb_permissions_subtitle),
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(bottom = DmTheme.spacing.md),
        )
        PermissionList(items, requester::request, Modifier.fillMaxWidth())
    }
}
