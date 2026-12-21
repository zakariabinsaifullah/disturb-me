package com.devzakaria.disturbme.feature.onboarding

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.devzakaria.disturbme.core.common.apps.InstalledApps
import com.devzakaria.disturbme.core.common.funnel.FunnelLog
import com.devzakaria.disturbme.core.common.location.CoarseLocation
import com.devzakaria.disturbme.core.common.permission.PermissionChecker
import com.devzakaria.disturbme.core.data.repository.CityRepository
import com.devzakaria.disturbme.core.data.repository.RuleRepository
import com.devzakaria.disturbme.core.data.repository.SettingsRepository
import com.devzakaria.disturbme.core.model.AppLanguage
import com.devzakaria.disturbme.core.model.AppPermission
import com.devzakaria.disturbme.core.model.CalculationMethod
import com.devzakaria.disturbme.core.model.City
import com.devzakaria.disturbme.core.model.Goal
import com.devzakaria.disturbme.core.model.Madhab
import com.devzakaria.disturbme.core.model.PrayerDefaults
import com.devzakaria.disturbme.core.model.PrayerLocation
import com.devzakaria.disturbme.core.model.StarterRules
import dagger.hilt.android.lifecycle.HiltViewModel
import java.util.Locale
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/** Rule names in the user's language, read from resources by the screen. */
data class StarterRuleNames(val prayer: String, val lessSocial: String, val focus: String)

@HiltViewModel
class OnboardingViewModel @Inject constructor(
    private val settings: SettingsRepository,
    private val rules: RuleRepository,
    private val permissions: PermissionChecker,
    private val installedApps: InstalledApps,
    private val location: CoarseLocation,
    private val cities: CityRepository,
    private val funnel: FunnelLog,
) : ViewModel() {
    private val _state = MutableStateFlow(OnboardingState())
    val state: StateFlow<OnboardingState> = _state.asStateFlow()

    init {
        val country = Locale.getDefault().country.ifEmpty { "BD" }
        _state.update {
            it.copy(
                method = PrayerDefaults.method(country),
                madhab = PrayerDefaults.madhab(country),
                granted = permissions.granted(),
            )
        }
        log("step", OnboardingStep.WELCOME.name)
        searchCities("")
    }

    fun searchCities(query: String) {
        _state.update { it.copy(cityQuery = query) }
        viewModelScope.launch {
            val results = cities.index().search(query)
            _state.update { if (it.cityQuery == query) it.copy(cityResults = results) else it }
        }
    }

    fun selectLanguage(language: AppLanguage) = _state.update { it.copy(language = language) }

    fun toggleGoal(goal: Goal) = _state.update {
        val goals = if (goal in it.goals) it.goals - goal else it.goals + goal
        it.copy(goals = goals, starterRules = goals)
    }

    fun next() {
        val s = _state.value
        if (!s.canContinue) return
        val nextStep = s.steps.getOrNull(s.stepIndex + 1) ?: return
        _state.update { it.copy(step = nextStep) }
        log("step", nextStep.name)
    }

    /** Returns false when already on the first step (so the screen lets the system handle Back). */
    fun back(): Boolean {
        val s = _state.value
        val previous = s.steps.getOrNull(s.stepIndex - 1) ?: return false
        _state.update { it.copy(step = previous) }
        return true
    }

    /** Called after the location permission dialog, whatever the answer. */
    fun useMyLocation() {
        if (!location.hasPermission()) {
            _state.update { it.copy(locationStatus = LocationStatus.FAILED) }
            log("location", "denied")
            return
        }
        _state.update { it.copy(locationStatus = LocationStatus.LOCATING) }
        viewModelScope.launch {
            val fix = location.current()
            if (fix == null) {
                _state.update { it.copy(locationStatus = LocationStatus.FAILED) }
                log("location", "no_fix")
                return@launch
            }
            val (city, km) = cities.index().nearest(fix.latitude, fix.longitude)
            // Within ~300 km the nearest listed city gives a fair name and country; further away, use the
            // phone's region and show only coordinates-based "My location".
            val near = km < NEAR_CITY_KM
            val country = if (near) city.countryCode else Locale.getDefault().country
            val name = if (near) cityName(city) else ""
            setLocation(PrayerLocation(fix.latitude, fix.longitude, name, country))
            log("location", "gps")
        }
    }

    fun pickCity(city: City) {
        setLocation(city.toLocation(useBangla = isBangla()))
        log("location", "city:${city.id}")
    }

    fun setMethod(method: CalculationMethod) = _state.update { it.copy(method = method) }

    fun setMadhab(madhab: Madhab) = _state.update { it.copy(madhab = madhab) }

    /** Re-check permissions (the user may have come back from Settings). */
    fun refreshPermissions() {
        val before = _state.value.granted
        val now = permissions.granted()
        _state.update { it.copy(granted = now) }
        (now - before).forEach { log("granted", it.name) }
    }

    fun permissionSettingsIntents(permission: AppPermission) = permissions.settingsIntents(permission)

    fun isRuntimePrompt(permission: AppPermission) = permissions.isRuntimePrompt(permission)

    fun toggleStarterRule(goal: Goal) = _state.update {
        it.copy(starterRules = if (goal in it.starterRules) it.starterRules - goal else it.starterRules + goal)
    }

    fun finish(names: StarterRuleNames, onDone: () -> Unit) {
        val s = _state.value
        if (s.finishing) return
        _state.update { it.copy(finishing = true) }
        viewModelScope.launch {
            val social = installedApps.installedOf(StarterRules.socialCandidates)
            if (Goal.PRAYER in s.starterRules) rules.save(StarterRules.prayer(names.prayer))
            if (Goal.LESS_SOCIAL in s.starterRules) rules.save(StarterRules.lessSocial(names.lessSocial, social))
            if (Goal.FOCUS in s.starterRules) rules.save(StarterRules.focus(names.focus, social))
            settings.update { current ->
                current.copy(
                    language = s.language,
                    goals = s.goals,
                    prayer = current.prayer.copy(
                        location = s.location ?: current.prayer.location,
                        method = s.method,
                        madhab = s.madhab,
                    ),
                    onboardingDone = true,
                )
            }
            log(
                "finished",
                "goals=${s.goals.joinToString {
                    it.name
                }} rules=${s.starterRules.size} granted=${s.granted.size}",
            )
            onDone()
        }
    }

    private fun setLocation(loc: PrayerLocation) = _state.update {
        it.copy(
            location = loc,
            locationStatus = LocationStatus.IDLE,
            method = PrayerDefaults.method(loc.countryCode),
            madhab = PrayerDefaults.madhab(loc.countryCode),
        )
    }

    private fun isBangla() = _state.value.language == AppLanguage.BANGLA ||
        (_state.value.language == AppLanguage.SYSTEM && Locale.getDefault().language == "bn")

    private fun cityName(city: City) = city.name(isBangla())

    private fun log(name: String, detail: String) {
        viewModelScope.launch { funnel.event("onboarding_$name", detail) }
    }

    private companion object {
        // Districts and upazilas are close together, so a fix that far from any of them is abroad.
        const val NEAR_CITY_KM = 300.0
    }
}
