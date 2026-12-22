package com.devzakaria.disturbme.engine.disturb.cover

import com.devzakaria.disturbme.core.model.BuiltInMessage
import com.devzakaria.disturbme.core.model.CoverLook
import com.devzakaria.disturbme.core.model.Verse
import com.devzakaria.disturbme.core.model.Waqt

/** The words on a cover: an ayah, a built-in message, or the user's own text. */
sealed interface CoverText {
    data class Ayah(val verse: Verse) : CoverText

    data class BuiltIn(val message: BuiltInMessage) : CoverText

    data class Custom(val text: String) : CoverText
}

enum class CoverPhase {
    /** Counting down. */
    RUNNING,

    /** The user tapped Emergency and is choosing why. */
    EMERGENCY_REASONS,

    /** The timer ended; asking "Did you pray?". */
    CHECK_IN,
}

/** Everything the Cover screen draws. Built by CoverController once a second. */
data class CoverUiState(
    val ruleName: String,
    val waqt: Waqt?,
    val remainingMillis: Long,
    val totalMillis: Long,
    val look: CoverLook,
    val text: CoverText?,
    val emergencyEnabled: Boolean,
    val emergencyUnlockMinutes: Int,
    val phase: CoverPhase = CoverPhase.RUNNING,
    /** Normal strictness: seconds to hold Emergency before the reasons open; 0 opens them on tap (Easy). */
    val emergencyHoldSeconds: Int = 0,
    val ruleId: Long = 0,
    /** P12.11: the Pomodoro round; the ring then counts down to the next break. */
    val pomodoro: PomodoroPhase? = null,
)
