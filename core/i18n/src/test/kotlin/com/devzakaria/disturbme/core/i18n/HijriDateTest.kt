package com.devzakaria.disturbme.core.i18n

import com.google.common.truth.Truth.assertThat
import java.time.LocalDate
import org.junit.Test

class HijriDateTest {
    @Test
    fun matchesTheReferenceCalendar() {
        // Both dates checked against api.aladhan.com (Umm al-Qura).
        assertThat(HijriDate.of(LocalDate.of(2026, 12, 20))).isEqualTo(HijriDate(11, 7, 1448))
        assertThat(HijriDate.of(LocalDate.of(2026, 6, 21))).isEqualTo(HijriDate(6, 1, 1448))
    }

    @Test
    fun adjustmentShiftsTheDay() {
        assertThat(HijriDate.of(LocalDate.of(2026, 12, 20), adjustmentDays = -1)).isEqualTo(HijriDate(10, 7, 1448))
    }

    @Test
    fun namesInThreeLanguages() {
        val date = HijriDate(11, 7, 1448)
        assertThat(date.format(HijriLanguage.ENGLISH, DigitStyle.LATIN)).isEqualTo("11 Rajab 1448")
        assertThat(date.format(HijriLanguage.BANGLA, DigitStyle.BANGLA)).isEqualTo("১১ রজব ১৪৪৮")
        assertThat(hijriMonthName(HijriDate.RAMADAN, HijriLanguage.ARABIC)).isEqualTo("رمضان")
    }
}
