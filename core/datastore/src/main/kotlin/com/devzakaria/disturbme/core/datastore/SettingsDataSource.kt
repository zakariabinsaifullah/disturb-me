package com.devzakaria.disturbme.core.datastore

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.MutablePreferences
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.doublePreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import com.devzakaria.disturbme.core.model.AppLanguage
import com.devzakaria.disturbme.core.model.CalculationMethod
import com.devzakaria.disturbme.core.model.DigitPreference
import com.devzakaria.disturbme.core.model.Goal
import com.devzakaria.disturbme.core.model.Madhab
import com.devzakaria.disturbme.core.model.PrayerLocation
import com.devzakaria.disturbme.core.model.PrayerSettings
import com.devzakaria.disturbme.core.model.ThemePreference
import com.devzakaria.disturbme.core.model.UserSettings
import com.devzakaria.disturbme.core.model.Waqt
import java.time.Instant
import javax.inject.Inject
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

/**
 * Reads and writes [UserSettings] in a Preferences DataStore. Unknown or corrupt values fall back to defaults,
 * so an older app version's file never crashes a newer one.
 */
class SettingsDataSource @Inject constructor(private val dataStore: DataStore<Preferences>) {
    val settings: Flow<UserSettings> = dataStore.data.map { it.toSettings() }

    suspend fun update(transform: (UserSettings) -> UserSettings) {
        dataStore.edit { prefs -> prefs.write(transform(prefs.toSettings())) }
    }

    private fun Preferences.toSettings() = UserSettings(
        language = enumOr(Keys.language, AppLanguage.SYSTEM),
        digits = enumOr(Keys.digits, DigitPreference.AUTO),
        theme = enumOr(Keys.theme, ThemePreference.SYSTEM),
        use24HourClock = this[Keys.use24Hour] ?: false,
        prayer = PrayerSettings(
            method = enumOr(Keys.method, CalculationMethod.KARACHI),
            madhab = enumOr(Keys.madhab, Madhab.HANAFI),
            location = location(),
            adjustments = decodeAdjustments(this[Keys.adjustments]),
            hijriAdjustmentDays = this[Keys.hijriAdjustment] ?: 0,
        ),
        goals = this[Keys.goals].orEmpty().mapNotNull { name -> Goal.entries.firstOrNull { it.name == name } }.toSet(),
        onboardingDone = this[Keys.onboardingDone] ?: false,
        pinHash = this[Keys.pinHash],
        pauseAllUntil = this[Keys.pauseAllUntil]?.let(Instant::ofEpochMilli),
        prayerPauseUntil = this[Keys.prayerPauseUntil]?.let(Instant::ofEpochMilli),
    )

    private fun Preferences.location(): PrayerLocation? {
        val lat = this[Keys.latitude]
        val lon = this[Keys.longitude]
        return if (lat != null && lon != null) {
            PrayerLocation(lat, lon, this[Keys.locationName].orEmpty(), this[Keys.countryCode].orEmpty())
        } else {
            null
        }
    }

    private fun MutablePreferences.write(s: UserSettings) {
        this[Keys.language] = s.language.name
        this[Keys.digits] = s.digits.name
        this[Keys.theme] = s.theme.name
        this[Keys.use24Hour] = s.use24HourClock
        this[Keys.method] = s.prayer.method.name
        this[Keys.madhab] = s.prayer.madhab.name
        setOrRemove(Keys.latitude, s.prayer.location?.latitude)
        setOrRemove(Keys.longitude, s.prayer.location?.longitude)
        setOrRemove(Keys.locationName, s.prayer.location?.name)
        setOrRemove(Keys.countryCode, s.prayer.location?.countryCode)
        this[Keys.adjustments] = encodeAdjustments(s.prayer.adjustments)
        this[Keys.hijriAdjustment] = s.prayer.hijriAdjustmentDays
        this[Keys.goals] = s.goals.map { it.name }.toSet()
        this[Keys.onboardingDone] = s.onboardingDone
        setOrRemove(Keys.pinHash, s.pinHash)
        setOrRemove(Keys.pauseAllUntil, s.pauseAllUntil?.toEpochMilli())
        setOrRemove(Keys.prayerPauseUntil, s.prayerPauseUntil?.toEpochMilli())
    }

    private fun <T> MutablePreferences.setOrRemove(key: Preferences.Key<T>, value: T?) {
        if (value == null) remove(key) else this[key] = value
    }

    private inline fun <reified E : Enum<E>> Preferences.enumOr(key: Preferences.Key<String>, default: E): E =
        this[key]?.let { name -> enumValues<E>().firstOrNull { it.name == name } } ?: default

    private object Keys {
        val language = stringPreferencesKey("language")
        val digits = stringPreferencesKey("digits")
        val theme = stringPreferencesKey("theme")
        val use24Hour = booleanPreferencesKey("use_24_hour")
        val method = stringPreferencesKey("prayer_method")
        val madhab = stringPreferencesKey("prayer_madhab")
        val latitude = doublePreferencesKey("prayer_latitude")
        val longitude = doublePreferencesKey("prayer_longitude")
        val locationName = stringPreferencesKey("prayer_location_name")
        val countryCode = stringPreferencesKey("prayer_country_code")
        val adjustments = stringPreferencesKey("prayer_adjustments")
        val hijriAdjustment = intPreferencesKey("hijri_adjustment_days")
        val goals = stringSetPreferencesKey("goals")
        val onboardingDone = booleanPreferencesKey("onboarding_done")
        val pinHash = stringPreferencesKey("pin_hash")
        val pauseAllUntil = longPreferencesKey("pause_all_until")
        val prayerPauseUntil = longPreferencesKey("prayer_pause_until")
    }
}

/** "FAJR:2,ASR:-1" ↔ map. Unknown prayers and bad numbers are skipped. */
internal fun encodeAdjustments(map: Map<Waqt, Int>): String =
    map.filterValues { it != 0 }.entries.sortedBy { it.key.ordinal }.joinToString(",") { "${it.key.name}:${it.value}" }

internal fun decodeAdjustments(text: String?): Map<Waqt, Int> = text.orEmpty().split(',').mapNotNull { part ->
    val (name, value) = part.split(':').takeIf { it.size == 2 } ?: return@mapNotNull null
    val waqt = Waqt.entries.firstOrNull { it.name == name } ?: return@mapNotNull null
    value.toIntOrNull()?.let { waqt to it }
}.toMap()
