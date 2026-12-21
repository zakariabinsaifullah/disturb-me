package com.devzakaria.disturbme.core.model

import java.time.Instant

enum class AppLanguage(val tag: String?) {
    SYSTEM(null),
    ENGLISH("en"),
    BANGLA("bn"),
}

/** What the user wants help with, chosen in onboarding. Decides which permissions and first rules to suggest. */
enum class Goal { PRAYER, LESS_SOCIAL, FOCUS }

enum class DigitPreference {
    /** Bangla digits when the app is in Bangla, Latin otherwise. */
    AUTO,
    LATIN,
    BANGLA,
}

enum class ThemePreference { SYSTEM, LIGHT, DARK }

/** Prayer time calculation methods, mapped to the Adhan library in engine:prayer. */
enum class CalculationMethod {
    KARACHI,
    MUSLIM_WORLD_LEAGUE,
    NORTH_AMERICA,
    UMM_AL_QURA,
    EGYPTIAN,
    DUBAI,
    QATAR,
    KUWAIT,
    SINGAPORE,
    TURKEY,
    MOON_SIGHTING_COMMITTEE,
}

/** Which school's rule decides the start of Asr. */
enum class Madhab { HANAFI, SHAFI }

data class PrayerLocation(
    val latitude: Double,
    val longitude: Double,
    val name: String,
    /** ISO 3166 country code, used to pick the default calculation method. */
    val countryCode: String,
)

data class PrayerSettings(
    val method: CalculationMethod = CalculationMethod.KARACHI,
    val madhab: Madhab = Madhab.HANAFI,
    val location: PrayerLocation? = null,
    /** Minutes added to (or taken from) each calculated time, to match the local mosque. */
    val adjustments: Map<Waqt, Int> = emptyMap(),
    /** Days added to the calculated Hijri date for local moon sighting (−2..2). */
    val hijriAdjustmentDays: Int = 0,
)

data class UserSettings(
    val language: AppLanguage = AppLanguage.SYSTEM,
    val digits: DigitPreference = DigitPreference.AUTO,
    val theme: ThemePreference = ThemePreference.SYSTEM,
    val use24HourClock: Boolean = false,
    val prayer: PrayerSettings = PrayerSettings(),
    val goals: Set<Goal> = emptySet(),
    val onboardingDone: Boolean = false,
    /** Hash of the optional settings PIN (v1.1); null when no PIN is set. */
    val pinHash: String? = null,
    /** "Pause all" is on until this moment. */
    val pauseAllUntil: Instant? = null,
    /**
     * Private "pause prayer reminders for N days" (e.g. during menstruation). Never shown with a label.
     */
    val prayerPauseUntil: Instant? = null,
)
