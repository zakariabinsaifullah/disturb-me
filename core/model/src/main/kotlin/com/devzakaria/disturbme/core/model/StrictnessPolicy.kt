package com.devzakaria.disturbme.core.model

/**
 * What each strictness level allows (feature plan: "Strictness, emergency and anti-bypass").
 *
 * | Level  | Snooze        | Emergency                    | Edit or delete while active | Stop protection |
 * | Easy   | 3 × 5 min     | opens right away             | allowed                     | allowed         |
 * | Normal | 1 × 5 min     | hold 5 s, then pick a reason | wait 60 s first             | with a warning  |
 * | Strict | none          | wait 30 s (v1.1)             | locked until the rule ends  | v1.1            |
 */
object StrictnessPolicy {
    const val SNOOZE_MINUTES = 5
    private const val EASY_SNOOZES = 3
    private const val NORMAL_SNOOZES = 1
    private const val NORMAL_HOLD_SECONDS = 5
    private const val STRICT_HOLD_SECONDS = 30
    private const val NORMAL_EDIT_WAIT_SECONDS = 60
    private const val ALARM_HOLD_SECONDS = 3
    private const val STRICT_ALARM_HOLD_SECONDS = 5

    /** Emergency unlock lengths the user can pick (P7.6). */
    val EMERGENCY_UNLOCK_CHOICES = listOf(5, 15)

    /** Levels a user can choose in v1.0; Strict arrives in v1.1. */
    val SELECTABLE = listOf(Strictness.EASY, Strictness.NORMAL)

    /** How many times one firing may be snoozed. */
    fun maxSnoozes(strictness: Strictness): Int = when (strictness) {
        Strictness.EASY -> EASY_SNOOZES
        Strictness.NORMAL -> NORMAL_SNOOZES
        Strictness.STRICT -> 0
    }

    fun canSnooze(strictness: Strictness, snoozedSoFar: Int): Boolean = snoozedSoFar < maxSnoozes(strictness)

    /** Seconds the Emergency button must be held before the reasons appear; 0 opens them right away. */
    fun emergencyHoldSeconds(strictness: Strictness): Int = when (strictness) {
        Strictness.EASY -> 0
        Strictness.NORMAL -> NORMAL_HOLD_SECONDS
        Strictness.STRICT -> STRICT_HOLD_SECONDS
    }

    /**
     * How an Alarm is stopped (P12.1): 0 = slide to stop (Easy); otherwise hold Stop for this many seconds, so a
     * half-asleep tap can't silence it.
     */
    fun alarmStopHoldSeconds(strictness: Strictness): Int = when (strictness) {
        Strictness.EASY -> 0
        Strictness.NORMAL -> ALARM_HOLD_SECONDS
        Strictness.STRICT -> STRICT_ALARM_HOLD_SECONDS
    }

    /** Whether turning the rule off shows a "your protection stops" warning first. */
    fun warnsBeforeStopping(strictness: Strictness): Boolean = strictness != Strictness.EASY

    /**
     * Whether a change may happen now. Only an *active* rule is guarded: outside its time the user can always
     * edit it. [waitedSeconds] is how long the user has already waited on the guard screen.
     */
    fun editGate(strictness: Strictness, ruleIsActive: Boolean, waitedSeconds: Long = 0): EditGate = when {
        !ruleIsActive || strictness == Strictness.EASY -> EditGate.Allowed
        strictness == Strictness.STRICT -> EditGate.Locked
        waitedSeconds >= NORMAL_EDIT_WAIT_SECONDS -> EditGate.Allowed
        else -> EditGate.Wait(NORMAL_EDIT_WAIT_SECONDS - waitedSeconds)
    }

    const val EDIT_WAIT_SECONDS = NORMAL_EDIT_WAIT_SECONDS.toLong()
}

/** Whether a rule may be edited, turned off or deleted right now (P7.9). */
sealed interface EditGate {
    data object Allowed : EditGate

    data class Wait(val secondsLeft: Long) : EditGate

    /** Strict: locked until the rule's time ends. */
    data object Locked : EditGate
}
