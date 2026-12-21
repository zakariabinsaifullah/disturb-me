package com.devzakaria.disturbme.feature.prayer.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.devzakaria.disturbme.core.data.repository.CityRepository
import com.devzakaria.disturbme.core.data.repository.SettingsRepository
import com.devzakaria.disturbme.core.model.CalculationMethod
import com.devzakaria.disturbme.core.model.City
import com.devzakaria.disturbme.core.model.Madhab
import com.devzakaria.disturbme.core.model.PrayerDefaults
import com.devzakaria.disturbme.core.model.UserSettings
import com.devzakaria.disturbme.core.model.Waqt
import com.devzakaria.disturbme.core.model.time.DmClock
import dagger.hilt.android.lifecycle.HiltViewModel
import java.time.Duration
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/** P4.15: everything that changes prayer times, plus the private pause (P4.13). */
@HiltViewModel
class PrayerSettingsViewModel @Inject constructor(
    private val settings: SettingsRepository,
    private val cities: CityRepository,
    private val clock: DmClock,
) : ViewModel() {
    val state: StateFlow<UserSettings?> = settings.settings.stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(STOP_MS),
        null,
    )

    private val _cityQuery = MutableStateFlow("")
    val cityQuery: StateFlow<String> = _cityQuery.asStateFlow()

    private val _cityResults = MutableStateFlow<List<City>>(emptyList())
    val cityResults: StateFlow<List<City>> = _cityResults.asStateFlow()

    init {
        searchCities("")
    }

    fun searchCities(query: String) {
        _cityQuery.value = query
        viewModelScope.launch {
            val results = cities.index().search(query)
            if (_cityQuery.value == query) _cityResults.value = results
        }
    }

    /** A new place also resets method and Asr school to that country's defaults (the user can change them). */
    fun pickCity(city: City, bangla: Boolean) = update {
        it.copy(
            prayer = it.prayer.copy(
                location = city.toLocation(bangla),
                method = PrayerDefaults.method(city.countryCode),
                madhab = PrayerDefaults.madhab(city.countryCode),
            ),
        )
    }

    fun setMethod(method: CalculationMethod) = update { it.copy(prayer = it.prayer.copy(method = method)) }

    fun setMadhab(madhab: Madhab) = update { it.copy(prayer = it.prayer.copy(madhab = madhab)) }

    fun adjust(waqt: Waqt, delta: Int) = update {
        val current = it.prayer.adjustments[waqt] ?: 0
        val next = (current + delta).coerceIn(-MAX_ADJUST, MAX_ADJUST)
        it.copy(prayer = it.prayer.copy(adjustments = it.prayer.adjustments + (waqt to next)))
    }

    fun adjustHijri(delta: Int) = update {
        it.copy(
            prayer = it.prayer.copy(
                hijriAdjustmentDays = (it.prayer.hijriAdjustmentDays + delta).coerceIn(
                    -MAX_HIJRI_SHIFT,
                    MAX_HIJRI_SHIFT,
                ),
            ),
        )
    }

    fun pausePrayers(days: Int?) = viewModelScope.launch {
        settings.pausePrayers(days?.let { clock.now().plus(Duration.ofDays(it.toLong())) })
    }

    private fun update(transform: (UserSettings) -> UserSettings) {
        viewModelScope.launch { settings.update(transform) }
    }

    private companion object {
        const val STOP_MS = 5_000L
        const val MAX_ADJUST = 30
        const val MAX_HIJRI_SHIFT = 2
    }
}
