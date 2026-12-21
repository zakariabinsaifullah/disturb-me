package com.devzakaria.disturbme.core.i18n

import java.time.LocalDate
import java.time.chrono.HijrahDate
import java.time.temporal.ChronoField

/** A Hijri (Umm al-Qura) date. [month] is 1..12. */
data class HijriDate(val day: Int, val month: Int, val year: Int) {
    companion object {
        /**
         * The Hijri date for a Gregorian date. [adjustmentDays] (−2..2) shifts it for local moon sighting:
         * Bangladesh is often a day behind the calculated calendar.
         */
        fun of(date: LocalDate, adjustmentDays: Int = 0): HijriDate {
            val h = HijrahDate.from(date.plusDays(adjustmentDays.toLong()))
            return HijriDate(h.get(ChronoField.DAY_OF_MONTH), h.get(ChronoField.MONTH_OF_YEAR), h.get(ChronoField.YEAR))
        }

        const val RAMADAN = 9
    }
}

enum class HijriLanguage { ENGLISH, BANGLA, ARABIC }

private const val MONTHS = 12

private val ENGLISH_MONTHS = listOf(
    "Muharram", "Safar", "Rabi al-Awwal", "Rabi al-Thani", "Jumada al-Ula", "Jumada al-Akhirah",
    "Rajab", "Sha'ban", "Ramadan", "Shawwal", "Dhu al-Qa'dah", "Dhu al-Hijjah",
)

private val BANGLA_MONTHS = listOf(
    "মুহাররম", "সফর", "রবিউল আউয়াল", "রবিউস সানি", "জমাদিউল আউয়াল", "জমাদিউস সানি",
    "রজব", "শাবান", "রমজান", "শাওয়াল", "জিলকদ", "জিলহজ",
)

private val ARABIC_MONTHS = listOf(
    "محرم", "صفر", "ربيع الأول", "ربيع الآخر", "جمادى الأولى", "جمادى الآخرة",
    "رجب", "شعبان", "رمضان", "شوال", "ذو القعدة", "ذو الحجة",
)

fun hijriMonthName(month: Int, language: HijriLanguage): String {
    require(month in 1..MONTHS) { "Hijri month must be 1..$MONTHS" }
    return when (language) {
        HijriLanguage.ENGLISH -> ENGLISH_MONTHS
        HijriLanguage.BANGLA -> BANGLA_MONTHS
        HijriLanguage.ARABIC -> ARABIC_MONTHS
    }[month - 1]
}

/** "11 Rajab 1448" / "১১ রজব ১৪৪৮". */
fun HijriDate.format(language: HijriLanguage, digits: DigitStyle): String =
    "$day ${hijriMonthName(month, language)} $year".withDigits(digits)
