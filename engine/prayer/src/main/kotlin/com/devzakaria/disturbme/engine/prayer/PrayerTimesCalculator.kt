package com.devzakaria.disturbme.engine.prayer

import com.batoulapps.adhan.CalculationMethod as AdhanMethod
import com.batoulapps.adhan.CalculationParameters
import com.batoulapps.adhan.Coordinates
import com.batoulapps.adhan.HighLatitudeRule
import com.batoulapps.adhan.Madhab as AdhanMadhab
import com.batoulapps.adhan.PrayerAdjustments
import com.batoulapps.adhan.PrayerTimes
import com.batoulapps.adhan.data.DateComponents
import com.devzakaria.disturbme.core.model.CalculationMethod
import com.devzakaria.disturbme.core.model.Madhab
import com.devzakaria.disturbme.core.model.PrayerLocation
import com.devzakaria.disturbme.core.model.PrayerSettings
import com.devzakaria.disturbme.core.model.Waqt
import java.time.Instant
import java.time.LocalDate
import java.time.temporal.ChronoUnit
import java.util.Date
import javax.inject.Inject

/**
 * Offline prayer times (Adhan library). Everything runs on the phone: no network, no account.
 * The result is in absolute instants, so it is right in any time zone the phone is set to.
 */
class PrayerTimesCalculator @Inject constructor() {
    fun calculate(date: LocalDate, location: PrayerLocation, settings: PrayerSettings): DayPrayerTimes {
        val params = parameters(settings.method).apply {
            madhab = if (settings.madhab == Madhab.HANAFI) AdhanMadhab.HANAFI else AdhanMadhab.SHAFI
            adjustments = settings.adjustments.toAdhan()
            // Far north (UK summer) the sun never gets low enough for the Fajr/Isha angles. There is no single
            // right answer; the twilight-angle rule is the most widely used (and AlAdhan's default). Users
            // following a local mosque timetable can fine-tune with per-prayer adjustments.
            highLatitudeRule = HighLatitudeRule.TWILIGHT_ANGLE
        }
        val times = PrayerTimes(
            Coordinates(location.latitude, location.longitude),
            DateComponents(date.year, date.monthValue, date.dayOfMonth),
            params,
        )
        return DayPrayerTimes(
            date = date,
            fajr = times.fajr.toMinute(),
            sunrise = times.sunrise.toMinute(),
            dhuhr = times.dhuhr.toMinute(),
            asr = times.asr.toMinute(),
            maghrib = times.maghrib.toMinute(),
            isha = times.isha.toMinute(),
        )
    }

    private fun parameters(method: CalculationMethod): CalculationParameters = when (method) {
        CalculationMethod.KARACHI -> AdhanMethod.KARACHI.parameters

        CalculationMethod.MUSLIM_WORLD_LEAGUE -> AdhanMethod.MUSLIM_WORLD_LEAGUE.parameters

        CalculationMethod.NORTH_AMERICA -> AdhanMethod.NORTH_AMERICA.parameters

        CalculationMethod.UMM_AL_QURA -> AdhanMethod.UMM_AL_QURA.parameters

        CalculationMethod.EGYPTIAN -> AdhanMethod.EGYPTIAN.parameters

        CalculationMethod.DUBAI -> AdhanMethod.DUBAI.parameters

        CalculationMethod.QATAR -> AdhanMethod.QATAR.parameters

        CalculationMethod.KUWAIT -> AdhanMethod.KUWAIT.parameters

        CalculationMethod.SINGAPORE -> AdhanMethod.SINGAPORE.parameters

        CalculationMethod.MOON_SIGHTING_COMMITTEE -> AdhanMethod.MOON_SIGHTING_COMMITTEE.parameters

        // Diyanet: Fajr 18°, Isha 17°, plus its published offsets (as in Adhan's newer releases).
        CalculationMethod.TURKEY -> CalculationParameters(TURKEY_FAJR, TURKEY_ISHA, AdhanMethod.OTHER)
            .withMethodAdjustments(TurkeyOffsets)
    }

    /** Adhan rounds to the minute but leaves stray milliseconds; alarms should ring at :00. */
    private fun Date.toMinute(): Instant = toInstant().truncatedTo(ChronoUnit.MINUTES)

    private fun Map<Waqt, Int>.toAdhan() = PrayerAdjustments(
        this[Waqt.FAJR] ?: 0,
        0,
        this[Waqt.DHUHR] ?: 0,
        this[Waqt.ASR] ?: 0,
        this[Waqt.MAGHRIB] ?: 0,
        this[Waqt.ISHA] ?: 0,
    )

    private companion object {
        /** Minutes Diyanet adds to fajr, sunrise, dhuhr, asr, maghrib, isha. */
        val TurkeyOffsets = PrayerAdjustments(0, -7, 5, 4, 7, 0)
        const val TURKEY_FAJR = 18.0
        const val TURKEY_ISHA = 17.0
    }
}
