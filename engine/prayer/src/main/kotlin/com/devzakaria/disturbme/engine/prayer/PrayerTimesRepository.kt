package com.devzakaria.disturbme.engine.prayer

import com.devzakaria.disturbme.core.data.repository.SettingsRepository
import com.devzakaria.disturbme.core.i18n.HijriDate
import com.devzakaria.disturbme.core.model.PrayerLocation
import com.devzakaria.disturbme.core.model.PrayerSettings
import com.devzakaria.disturbme.core.model.time.DmClock
import java.time.Instant
import java.time.LocalDate
import javax.inject.Inject
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map

/** Everything a screen needs about prayer "right now". */
data class PrayerDay(
    val now: Instant,
    val today: DayPrayerTimes,
    val tomorrow: DayPrayerTimes,
    val moment: PrayerMoment,
    val hijri: HijriDate,
    val location: PrayerLocation,
    val settings: PrayerSettings,
)

/** Prayer times from the user's settings. Emits null until a location or city has been chosen. */
class PrayerTimesRepository @Inject constructor(
    private val settings: SettingsRepository,
    private val calculator: PrayerTimesCalculator,
    private val clock: DmClock,
) {
    /** Updates every minute (for countdowns and the current prayer) and whenever settings change. */
    fun observeDay(): Flow<PrayerDay?> = combine(
        settings.settings.map { it.prayer }.distinctUntilChanged(),
        minuteTicker(),
    ) { prayer, now -> dayAt(now, prayer) }

    /** Times for one date, or null without a location. */
    suspend fun timesFor(date: LocalDate): DayPrayerTimes? {
        val prayer = settings.settings.first().prayer
        val location = prayer.location ?: return null
        return calculator.calculate(date, location, prayer)
    }

    fun dayAt(now: Instant, prayer: PrayerSettings): PrayerDay? {
        val location = prayer.location ?: return null
        val date = now.atZone(clock.zone()).toLocalDate()
        val today = calculator.calculate(date, location, prayer)
        val tomorrow = calculator.calculate(date.plusDays(1), location, prayer)
        return PrayerDay(
            now = now,
            today = today,
            tomorrow = tomorrow,
            moment = PrayerClock.moment(now, today, tomorrow),
            hijri = HijriDate.of(date, prayer.hijriAdjustmentDays),
            location = location,
            settings = prayer,
        )
    }

    /** "now", then again at the start of every minute. */
    private fun minuteTicker(): Flow<Instant> = flow {
        while (true) {
            val now = clock.now()
            emit(now)
            delay(MILLIS_PER_MINUTE - now.toEpochMilli() % MILLIS_PER_MINUTE)
        }
    }

    private companion object {
        const val MILLIS_PER_MINUTE = 60_000L
    }
}
