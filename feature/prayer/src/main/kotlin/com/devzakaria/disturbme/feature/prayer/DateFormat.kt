package com.devzakaria.disturbme.feature.prayer

import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.ui.platform.LocalConfiguration
import com.devzakaria.disturbme.core.i18n.withDigits
import com.devzakaria.disturbme.core.ui.currentDigitStyle
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle

/** "20 Dec 2026" / "২০ ডিসে, ২০২৬" in the app's language and digits. */
@Composable
@ReadOnlyComposable
internal fun formatDate(instant: Instant): String {
    val locale = LocalConfiguration.current.locales[0]
    return DateTimeFormatter.ofLocalizedDate(FormatStyle.MEDIUM).withLocale(locale)
        .format(instant.atZone(ZoneId.systemDefault()))
        .withDigits(currentDigitStyle())
}
