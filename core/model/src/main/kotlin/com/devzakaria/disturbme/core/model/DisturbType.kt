package com.devzakaria.disturbme.core.model

import kotlinx.serialization.Serializable

/** How a rule disturbs, from gentlest to strongest. A rule can use several. */
@Serializable
enum class DisturbType {
    /** Heads-up notification with actions; can be swiped away. */
    NOTIFICATION,

    /** Full-screen ringing screen over the lock screen; rings until stopped (v1.1). */
    ALARM,

    /** Turns the screen off and locks the phone. Needs Device admin; not offered (left out of v1.1). */
    SCREEN_LOCK,

    /** Full-screen page with a timer that covers the app or the phone. */
    COVER_SCREEN,
}

/**
 * One disturb at a moment relative to the trigger.
 * [offsetMinutes] is negative for "before" (e.g. -15 = 15 minutes before Asr) and 0 for "at the time".
 * For prayer rules, [waqt] limits the step to one prayer; null means every prayer in the rule.
 */
@Serializable
data class DisturbStep(val type: DisturbType, val offsetMinutes: Int = 0, val waqt: Waqt? = null)

/**
 * If the user ignores a disturb, step up: e.g. Notification, then 2 min later Alarm, then 5 min later Cover.
 * [afterMinutes] counts from the previous step. An empty list means no escalation.
 */
@Serializable
data class EscalationStep(val type: DisturbType, val afterMinutes: Int)
