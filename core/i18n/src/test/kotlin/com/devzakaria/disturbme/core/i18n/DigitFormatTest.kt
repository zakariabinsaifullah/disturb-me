package com.devzakaria.disturbme.core.i18n

import com.google.common.truth.Truth.assertThat
import org.junit.Test

class DigitFormatTest {
    @Test
    fun banglaDigitsReplaceOnlyDigits() {
        assertThat("Asr 4:05 PM".withDigits(DigitStyle.BANGLA)).isEqualTo("Asr ৪:০৫ PM")
        assertThat("0123456789".withDigits(DigitStyle.BANGLA)).isEqualTo("০১২৩৪৫৬৭৮৯")
    }

    @Test
    fun latinLeavesTextUnchanged() {
        assertThat("৫ মিনিট 5".withDigits(DigitStyle.LATIN)).isEqualTo("৫ মিনিট 5")
    }

    @Test
    fun banglaDigitsParseBack() {
        assertThat("১২:৩০".toLatinDigits()).isEqualTo("12:30")
    }

    @Test
    fun countdownUnderAnHour() {
        assertThat(formatCountdown(299, DigitStyle.LATIN)).isEqualTo("4:59")
        assertThat(formatCountdown(5, DigitStyle.BANGLA)).isEqualTo("০:০৫")
    }

    @Test
    fun countdownOverAnHourAndNegative() {
        assertThat(formatCountdown(3_899, DigitStyle.LATIN)).isEqualTo("1:04:59")
        assertThat(formatCountdown(-10, DigitStyle.LATIN)).isEqualTo("0:00")
    }

    @Test
    fun clock12And24Hour() {
        assertThat(formatClock(16, 5, use24Hour = false, DigitStyle.LATIN)).isEqualTo("4:05")
        assertThat(formatClock(0, 0, use24Hour = false, DigitStyle.LATIN)).isEqualTo("12:00")
        assertThat(formatClock(16, 5, use24Hour = true, DigitStyle.BANGLA)).isEqualTo("১৬:০৫")
    }
}

class TimeOfDayFormatTest {
    @Test
    fun englishUsesAmPm() {
        assertThat(
            formatTimeOfDay(java.time.LocalTime.of(16, 21), false, DigitStyle.LATIN, bangla = false),
        ).isEqualTo("4:21 PM")
        assertThat(
            formatTimeOfDay(java.time.LocalTime.of(0, 5), false, DigitStyle.LATIN, bangla = false),
        ).isEqualTo("12:05 AM")
    }

    @Test
    fun banglaUsesDayParts() {
        assertThat(
            formatTimeOfDay(java.time.LocalTime.of(16, 21), false, DigitStyle.BANGLA, bangla = true),
        ).isEqualTo("বিকেল ৪:২১")
        assertThat(
            formatTimeOfDay(java.time.LocalTime.of(5, 15), false, DigitStyle.BANGLA, bangla = true),
        ).isEqualTo("ভোর ৫:১৫")
        assertThat(
            formatTimeOfDay(java.time.LocalTime.of(18, 37), false, DigitStyle.BANGLA, bangla = true),
        ).isEqualTo("সন্ধ্যা ৬:৩৭")
    }

    @Test
    fun twentyFourHourHasNoSuffix() {
        assertThat(
            formatTimeOfDay(java.time.LocalTime.of(16, 21), true, DigitStyle.LATIN, bangla = true),
        ).isEqualTo("16:21")
    }
}
