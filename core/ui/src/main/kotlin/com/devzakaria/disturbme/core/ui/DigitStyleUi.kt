package com.devzakaria.disturbme.core.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.ui.platform.LocalConfiguration
import com.devzakaria.disturbme.core.i18n.DigitStyle
import com.devzakaria.disturbme.core.i18n.formatTimeOfDay
import com.devzakaria.disturbme.core.model.DigitPreference
import java.time.Instant
import java.time.ZoneId

/** True when the app is showing Bangla. */
@Composable
@ReadOnlyComposable
fun isBangla(): Boolean = LocalConfiguration.current.locales[0].language == "bn"

/** The digits to show: the user's choice, or Bangla digits in Bangla and Latin otherwise (AUTO). */
@Composable
@ReadOnlyComposable
fun currentDigitStyle(preference: DigitPreference = DigitPreference.AUTO): DigitStyle = when (preference) {
    DigitPreference.LATIN -> DigitStyle.LATIN
    DigitPreference.BANGLA -> DigitStyle.BANGLA
    DigitPreference.AUTO -> if (isBangla()) DigitStyle.BANGLA else DigitStyle.LATIN
}

/** "4:21 PM" / "বিকেল ৪:২১" in the phone's time zone. */
@Composable
@ReadOnlyComposable
fun formatTime(instant: Instant, use24Hour: Boolean, digits: DigitPreference = DigitPreference.AUTO): String =
    formatTimeOfDay(instant, ZoneId.systemDefault(), use24Hour, currentDigitStyle(digits), isBangla())
