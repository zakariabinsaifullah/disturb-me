package com.devzakaria.disturbme.core.model

import kotlinx.serialization.Serializable

/** The five daily prayers, in order. Extras (Jumu'ah, Tahajjud…) are added in Phase 4. */
@Serializable
enum class Waqt { FAJR, DHUHR, ASR, MAGHRIB, ISHA }

/** How a prayer stands today, from check-ins (P4.11) and the clock. */
@Serializable
enum class PrayerStatus {
    /** Its time has not come yet. */
    UPCOMING,

    /** Its time is now and the user has not checked in. */
    CURRENT,

    /** Checked in as prayed on time. */
    ON_TIME,

    /** Checked in as prayed late. */
    LATE,

    /** The user answered "not this time". */
    MISSED,

    /** Its time has ended and the user hasn't answered. Shown only, never stored, never counted as missed. */
    UNMARKED,
}
