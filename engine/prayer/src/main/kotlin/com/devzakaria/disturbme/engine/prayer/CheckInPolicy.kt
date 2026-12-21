package com.devzakaria.disturbme.engine.prayer

import com.devzakaria.disturbme.core.model.PrayerStatus
import com.devzakaria.disturbme.core.model.Waqt
import java.time.Instant

/** "I prayed" from a notification: on time while the prayer's time lasts, late after it ends. */
object CheckInPolicy {
    fun statusForPrayedNow(waqt: Waqt, now: Instant, today: DayPrayerTimes, tomorrow: DayPrayerTimes): PrayerStatus {
        val end = when (waqt) {
            Waqt.FAJR -> today.sunrise
            Waqt.DHUHR -> today.asr
            Waqt.ASR -> today.maghrib
            Waqt.MAGHRIB -> today.isha
            Waqt.ISHA -> tomorrow.fajr
        }
        return if (now < end) PrayerStatus.ON_TIME else PrayerStatus.LATE
    }
}
