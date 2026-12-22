package com.devzakaria.disturbme.engine.disturb.alarm

import com.devzakaria.disturbme.core.model.TriggerKind
import com.devzakaria.disturbme.core.model.Waqt

/** What the Alarm screen shows. */
data class AlarmUiState(
    val ruleId: Long,
    val ruleName: String,
    val kind: TriggerKind,
    /** The prayer this alarm is for, if any (picks the sky and the words). */
    val waqt: Waqt?,
    /** 0 = slide to stop (Easy); otherwise hold Stop for this many seconds. */
    val stopHoldSeconds: Int,
    val snoozesLeft: Int,
    val snoozeMinutes: Int,
    val use24Hour: Boolean,
    /** "Test this rule now": rings briefly, nothing is logged. */
    val preview: Boolean = false,
)

/** What the Alarm screen can do. */
class AlarmActions(val onStop: () -> Unit, val onSnooze: () -> Unit)
