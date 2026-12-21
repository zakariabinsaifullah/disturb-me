package com.devzakaria.disturbme.feature.onboarding

import android.Manifest
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.devzakaria.disturbme.core.designsystem.component.DmButton
import com.devzakaria.disturbme.core.designsystem.component.DmButtonStyle
import com.devzakaria.disturbme.core.designsystem.component.StepProgress
import com.devzakaria.disturbme.core.designsystem.theme.DmTheme
import com.devzakaria.disturbme.core.model.AppLanguage
import com.devzakaria.disturbme.core.model.AppPermission
import com.devzakaria.disturbme.core.model.CalculationMethod
import com.devzakaria.disturbme.core.model.City
import com.devzakaria.disturbme.core.model.Goal
import com.devzakaria.disturbme.core.model.Madhab
import com.devzakaria.disturbme.core.ui.LanguageController
import com.devzakaria.disturbme.core.ui.R as UiR
import com.devzakaria.disturbme.feature.onboarding.permission.rememberPermissionRequester
import com.devzakaria.disturbme.feature.onboarding.steps.FirstRulesStep
import com.devzakaria.disturbme.feature.onboarding.steps.GoalsStep
import com.devzakaria.disturbme.feature.onboarding.steps.PermissionsStep
import com.devzakaria.disturbme.feature.onboarding.steps.PrayerStep
import com.devzakaria.disturbme.feature.onboarding.steps.WelcomeStep

/** Wires the ViewModel to the system: language, permission dialogs and Settings screens, Back. */
@Composable
internal fun OnboardingRoute(onFinished: () -> Unit, viewModel: OnboardingViewModel = hiltViewModel()) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    LifecycleResumeEffect(Unit) {
        viewModel.refreshPermissions()
        onPauseOrDispose { }
    }
    BackHandler(enabled = state.stepIndex > 0) { viewModel.back() }
    val requester = rememberPermissionRequester(
        settingsIntents = viewModel::permissionSettingsIntents,
        isRuntimePrompt = viewModel::isRuntimePrompt,
        onResult = viewModel::refreshPermissions,
    )
    val locationLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) {
        viewModel.useMyLocation()
    }
    val names = StarterRuleNames(
        prayer = stringResource(UiR.string.starter_prayer_name),
        lessSocial = stringResource(UiR.string.starter_social_name),
        focus = stringResource(UiR.string.starter_focus_name),
    )
    OnboardingScreen(
        state = state,
        actions = OnboardingActions(
            onSelectLanguage = {
                viewModel.selectLanguage(it)
                LanguageController.apply(it)
            },
            onToggleGoal = viewModel::toggleGoal,
            onUseMyLocation = { locationLauncher.launch(Manifest.permission.ACCESS_COARSE_LOCATION) },
            onCityQuery = viewModel::searchCities,
            onPickCity = viewModel::pickCity,
            onMethod = viewModel::setMethod,
            onMadhab = viewModel::setMadhab,
            onRequestPermission = requester::request,
            onToggleStarterRule = viewModel::toggleStarterRule,
            onBack = { viewModel.back() },
            onNext = viewModel::next,
            onFinish = { viewModel.finish(names, onFinished) },
        ),
    )
}

data class OnboardingActions(
    val onSelectLanguage: (AppLanguage) -> Unit = {},
    val onToggleGoal: (Goal) -> Unit = {},
    val onUseMyLocation: () -> Unit = {},
    val onCityQuery: (String) -> Unit = {},
    val onPickCity: (City) -> Unit = {},
    val onMethod: (CalculationMethod) -> Unit = {},
    val onMadhab: (Madhab) -> Unit = {},
    val onRequestPermission: (AppPermission) -> Unit = {},
    val onToggleStarterRule: (Goal) -> Unit = {},
    val onBack: () -> Unit = {},
    val onNext: () -> Unit = {},
    val onFinish: () -> Unit = {},
)

/** Stateless: everything comes from [state], everything goes out through [actions] (easy to test and preview). */
@Composable
fun OnboardingScreen(state: OnboardingState, actions: OnboardingActions, modifier: Modifier = Modifier) {
    Surface(modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
        Column(Modifier.fillMaxSize().navigationBarsPadding()) {
            if (state.step != OnboardingStep.WELCOME) {
                Row(
                    Modifier.statusBarsPadding().padding(start = 4.dp, end = DmTheme.spacing.screen, top = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    IconButton(onClick = actions.onBack) {
                        Icon(
                            Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = stringResource(R.string.onb_back),
                        )
                    }
                    // The welcome page is not counted as a step.
                    StepProgress(
                        current = state.stepIndex,
                        total = state.steps.size - 1,
                        modifier = Modifier.weight(1f),
                    )
                }
            }
            AnimatedContent(
                targetState = state.step,
                transitionSpec = {
                    val forward = targetState.ordinal > initialState.ordinal
                    val direction = if (forward) 1 else -1
                    (slideInHorizontally { it / 4 * direction } + fadeIn()) togetherWith
                        (slideOutHorizontally { -it / 4 * direction } + fadeOut())
                },
                modifier = Modifier.weight(1f),
                label = "onboardingStep",
            ) { step -> StepContent(step, state, actions) }
            BottomButton(state, actions)
        }
    }
}

@Composable
private fun StepContent(step: OnboardingStep, state: OnboardingState, actions: OnboardingActions) {
    when (step) {
        OnboardingStep.WELCOME -> WelcomeStep(state.language, actions.onSelectLanguage)

        OnboardingStep.GOALS -> GoalsStep(state.goals, actions.onToggleGoal)

        OnboardingStep.PRAYER -> PrayerStep(
            location = state.location,
            locationStatus = state.locationStatus,
            method = state.method,
            madhab = state.madhab,
            onUseMyLocation = actions.onUseMyLocation,
            cityQuery = state.cityQuery,
            cityResults = state.cityResults,
            onCityQuery = actions.onCityQuery,
            onPickCity = actions.onPickCity,
            onMethod = actions.onMethod,
            onMadhab = actions.onMadhab,
        )

        OnboardingStep.PERMISSIONS -> PermissionsStep(state.permissions, actions.onRequestPermission)

        OnboardingStep.FIRST_RULES -> FirstRulesStep(state.goals, state.starterRules, actions.onToggleStarterRule)
    }
}

@Composable
private fun BottomButton(state: OnboardingState, actions: OnboardingActions) {
    val last = state.step == OnboardingStep.FIRST_RULES
    val label = when {
        last -> R.string.onb_start
        state.step == OnboardingStep.PERMISSIONS && !state.allPermissionsGranted -> R.string.onb_skip_for_now
        else -> R.string.onb_continue
    }
    DmButton(
        text = stringResource(label),
        onClick = if (last) actions.onFinish else actions.onNext,
        enabled = state.canContinue,
        style = if (label == R.string.onb_skip_for_now) DmButtonStyle.Outline else DmButtonStyle.Primary,
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = DmTheme.spacing.screen, vertical = DmTheme.spacing.md),
    )
}
