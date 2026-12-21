package com.devzakaria.disturbme.core.testing

import com.devzakaria.disturbme.core.model.ActiveDays
import com.devzakaria.disturbme.core.model.ActiveHours
import com.devzakaria.disturbme.core.model.DisturbStep
import com.devzakaria.disturbme.core.model.DisturbType
import com.devzakaria.disturbme.core.model.Rule
import com.devzakaria.disturbme.core.model.Strictness
import com.devzakaria.disturbme.core.model.Trigger
import com.devzakaria.disturbme.core.model.Waqt

/** Ready-made rules for tests. */
object SampleRules {
    fun prayer(id: Long = 1) = Rule(
        id = id,
        name = "5 waqt",
        trigger = Trigger.Prayer(),
        steps = listOf(
            DisturbStep(DisturbType.NOTIFICATION, offsetMinutes = -15),
            DisturbStep(DisturbType.COVER_SCREEN, offsetMinutes = 0),
            DisturbStep(DisturbType.ALARM, offsetMinutes = 0, waqt = Waqt.FAJR),
        ),
        strictness = Strictness.NORMAL,
    )

    fun facebook(id: Long = 2) = Rule(
        id = id,
        name = "Facebook",
        trigger = Trigger.AppLimit(
            packages = listOf("com.facebook.katana"),
            continuousLimitMinutes = 30,
            dailyLimitMinutes = 60,
        ),
        steps = listOf(DisturbStep(DisturbType.COVER_SCREEN)),
        strictness = Strictness.EASY,
        activeHours = ActiveHours(9 * 60, 17 * 60),
    )

    fun study(id: Long = 3) = Rule(
        id = id,
        name = "Study",
        trigger = Trigger.Schedule(window = ActiveHours(20 * 60, 22 * 60)),
        steps = listOf(DisturbStep(DisturbType.COVER_SCREEN)),
        strictness = Strictness.STRICT,
        activeDays = ActiveDays.SAT_TO_THU,
    )

    fun sleep(id: Long = 4) = Rule(
        id = id,
        name = "Sleep",
        trigger = Trigger.Schedule(window = ActiveHours(23 * 60 + 30, 6 * 60)),
        steps = listOf(DisturbStep(DisturbType.COVER_SCREEN)),
        activeDays = ActiveDays.SAT_TO_THU,
    )
}
