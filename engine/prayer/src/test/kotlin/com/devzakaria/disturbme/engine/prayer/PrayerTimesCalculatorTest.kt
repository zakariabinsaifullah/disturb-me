package com.devzakaria.disturbme.engine.prayer

import com.devzakaria.disturbme.core.model.CalculationMethod
import com.devzakaria.disturbme.core.model.Madhab
import com.devzakaria.disturbme.core.model.PrayerLocation
import com.devzakaria.disturbme.core.model.PrayerSettings
import com.devzakaria.disturbme.core.model.Waqt
import com.google.common.truth.Truth.assertThat
import com.google.common.truth.Truth.assertWithMessage
import java.time.Duration
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import kotlinx.serialization.Serializable
import kotlinx.serialization.builtins.ListSerializer
import kotlinx.serialization.json.Json
import org.junit.Test

/**
 * P4.16: our times against AlAdhan (api.aladhan.com) for 7 cities in winter and summer, saved as fixtures so
 * the test runs offline. Allowed difference: 2 minutes (rounding differs between implementations).
 * This checks the calculation; local mosque timetables (e.g. Islamic Foundation Bangladesh) still need a
 * human comparison, because mosques add their own minutes.
 */
class PrayerTimesCalculatorTest {
    @Serializable
    private data class Reference(
        val city: String,
        val lat: Double,
        val lon: Double,
        val tz: String,
        val date: String,
        val method: String,
        val madhab: String,
        val fajr: String,
        val sunrise: String,
        val dhuhr: String,
        val asr: String,
        val maghrib: String,
        val isha: String,
        val hijri: String,
    )

    private val references: List<Reference> = Json.decodeFromString(
        ListSerializer(Reference.serializer()),
        javaClass.getResource("/aladhan/reference.json")!!.readText(),
    )
    private val calculator = PrayerTimesCalculator()
    private val dateFormat = DateTimeFormatter.ofPattern("dd-MM-yyyy")

    @Test
    fun matchesReferenceWithinTwoMinutes() {
        assertThat(references).hasSize(14)
        references.forEach { ref ->
            val date = LocalDate.parse(ref.date, dateFormat)
            val zone = ZoneId.of(ref.tz)
            val times = calculator.calculate(
                date,
                PrayerLocation(ref.lat, ref.lon, ref.city, ""),
                PrayerSettings(CalculationMethod.valueOf(ref.method), Madhab.valueOf(ref.madhab)),
            )
            listOf(
                "fajr" to (times.fajr to ref.fajr),
                "sunrise" to (times.sunrise to ref.sunrise),
                "dhuhr" to (times.dhuhr to ref.dhuhr),
                "asr" to (times.asr to ref.asr),
                "maghrib" to (times.maghrib to ref.maghrib),
                "isha" to (times.isha to ref.isha),
            ).forEach { (name, pair) ->
                val (ours, expected) = pair
                val expectedInstant = date.atTime(LocalTime.parse(expected)).atZone(zone).toInstant()
                val diff = Duration.between(expectedInstant, ours).abs()
                assertWithMessage("${ref.city} ${ref.date} $name: ours ${ours.atZone(zone).toLocalTime()} vs $expected")
                    .that(diff.toMinutes()).isAtMost(2)
            }
        }
    }

    @Test
    fun hanafiAsrIsLaterThanShafi() {
        val dhaka = PrayerLocation(23.8103, 90.4125, "Dhaka", "BD")
        val date = LocalDate.of(2026, 12, 20)
        val hanafi = calculator.calculate(date, dhaka, PrayerSettings(madhab = Madhab.HANAFI))
        val shafi = calculator.calculate(date, dhaka, PrayerSettings(madhab = Madhab.SHAFI))
        assertThat(Duration.between(shafi.asr, hanafi.asr).toMinutes()).isIn(30L..80L)
    }

    @Test
    fun userAdjustmentsMoveOnlyThatPrayer() {
        val dhaka = PrayerLocation(23.8103, 90.4125, "Dhaka", "BD")
        val date = LocalDate.of(2026, 12, 20)
        val base = calculator.calculate(date, dhaka, PrayerSettings())
        val moved = calculator.calculate(
            date,
            dhaka,
            PrayerSettings(adjustments = mapOf(Waqt.ASR to 10, Waqt.FAJR to -3)),
        )
        assertThat(Duration.between(base.asr, moved.asr).toMinutes()).isEqualTo(10)
        assertThat(Duration.between(base.fajr, moved.fajr).toMinutes()).isEqualTo(-3)
        assertThat(moved.dhuhr).isEqualTo(base.dhuhr)
    }

    @Test
    fun everyMethodGivesOrderedTimes() {
        val london = PrayerLocation(51.5074, -0.1278, "London", "GB")
        CalculationMethod.entries.forEach { method ->
            // Midsummer in London is the hardest case (Isha angle never reached).
            val t = calculator.calculate(LocalDate.of(2026, 6, 21), london, PrayerSettings(method = method))
            assertWithMessage(
                method.name,
            ).that(listOf(t.fajr, t.sunrise, t.dhuhr, t.asr, t.maghrib, t.isha)).isInOrder()
        }
    }
}
