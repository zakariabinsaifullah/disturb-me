package com.devzakaria.disturbme.feature.settings

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.devzakaria.disturbme.core.common.permission.PermissionChecker
import com.devzakaria.disturbme.core.data.repository.RuleRepository
import com.devzakaria.disturbme.core.data.repository.SettingsRepository
import com.devzakaria.disturbme.core.model.AppLanguage
import com.devzakaria.disturbme.core.model.DigitPreference
import com.devzakaria.disturbme.core.model.PermissionRequirements
import com.devzakaria.disturbme.core.model.ThemePreference
import com.devzakaria.disturbme.core.model.UserSettings
import com.devzakaria.disturbme.core.ui.LanguageController
import com.devzakaria.disturbme.core.ui.StarterNames
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class SettingsUiState(val settings: UserSettings? = null, val missingPermissions: Int = 0)

/** P8.18: language, digits, theme and clock; P8.19: how many permissions need attention. */
@HiltViewModel
class SettingsViewModel @Inject constructor(
    private val settings: SettingsRepository,
    private val checker: PermissionChecker,
    private val rules: RuleRepository,
    @param:ApplicationContext private val context: Context,
) : ViewModel() {
    private val granted = MutableStateFlow(checker.granted())

    val state: StateFlow<SettingsUiState> = combine(settings.settings, granted, rules.observeRules()) { s, g, r ->
        SettingsUiState(s, PermissionRequirements.missingForRules(r, g).size)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_MS), SettingsUiState())

    /** The per-app language API switches without a restart (and survives one). */
    fun setLanguage(language: AppLanguage) {
        LanguageController.apply(language, state.value.settings?.digits ?: DigitPreference.AUTO)
        update { it.copy(language = language) }
        viewModelScope.launch {
            val renames = StarterNames.renames(context, language.tag)
            rules.observeRules().first().forEach { rule ->
                renames[rule.name]?.let { rules.save(rule.copy(name = it)) }
            }
        }
    }

    /** Also re-applies the locale, so numbers inside sentences ("২৫ মিনিট") follow the choice (P10.4). */
    fun setDigits(digits: DigitPreference) {
        LanguageController.apply(state.value.settings?.language ?: LanguageController.current(), digits)
        update { it.copy(digits = digits) }
    }

    fun setTheme(theme: ThemePreference) = update { it.copy(theme = theme) }

    fun set24Hour(on: Boolean) = update { it.copy(use24HourClock = on) }

    fun refresh() {
        granted.value = checker.granted()
    }

    private fun update(transform: (UserSettings) -> UserSettings) {
        viewModelScope.launch { settings.update(transform) }
    }

    private companion object {
        const val STOP_MS = 5_000L
    }
}
