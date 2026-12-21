package com.devzakaria.disturbme.core.ui

import androidx.annotation.StringRes
import androidx.compose.ui.graphics.vector.ImageVector
import com.devzakaria.disturbme.core.designsystem.icon.DmIcons
import com.devzakaria.disturbme.core.designsystem.theme.SkyPhase
import com.devzakaria.disturbme.core.model.PrayerStatus
import com.devzakaria.disturbme.core.model.Strictness
import com.devzakaria.disturbme.core.model.Waqt

@get:StringRes
val Waqt.labelRes: Int
    get() = when (this) {
        Waqt.FAJR -> R.string.waqt_fajr
        Waqt.DHUHR -> R.string.waqt_dhuhr
        Waqt.ASR -> R.string.waqt_asr
        Waqt.MAGHRIB -> R.string.waqt_maghrib
        Waqt.ISHA -> R.string.waqt_isha
    }

val Waqt.icon: ImageVector
    get() = when (this) {
        Waqt.FAJR -> DmIcons.Fajr
        Waqt.DHUHR -> DmIcons.Dhuhr
        Waqt.ASR -> DmIcons.Asr
        Waqt.MAGHRIB -> DmIcons.Maghrib
        Waqt.ISHA -> DmIcons.Isha
    }

val Waqt.skyPhase: SkyPhase
    get() = when (this) {
        Waqt.FAJR -> SkyPhase.FAJR
        Waqt.DHUHR -> SkyPhase.DHUHR
        Waqt.ASR -> SkyPhase.ASR
        Waqt.MAGHRIB -> SkyPhase.MAGHRIB
        Waqt.ISHA -> SkyPhase.ISHA
    }

@get:StringRes
val PrayerStatus.labelRes: Int
    get() = when (this) {
        PrayerStatus.UPCOMING -> R.string.prayer_status_upcoming
        PrayerStatus.CURRENT -> R.string.prayer_status_current
        PrayerStatus.ON_TIME -> R.string.prayer_status_on_time
        PrayerStatus.LATE -> R.string.prayer_status_late
        PrayerStatus.MISSED -> R.string.prayer_status_missed
        PrayerStatus.UNMARKED -> R.string.prayer_status_unmarked
    }

@get:StringRes
val Strictness.labelRes: Int
    get() = when (this) {
        Strictness.EASY -> R.string.strictness_easy
        Strictness.NORMAL -> R.string.strictness_normal
        Strictness.STRICT -> R.string.strictness_strict
    }
