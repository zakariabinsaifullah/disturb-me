package com.devzakaria.disturbme.engine.disturb.cover

import com.devzakaria.disturbme.core.model.CoverEndAction
import com.devzakaria.disturbme.core.model.CoverLook
import com.devzakaria.disturbme.core.model.CoverMessage
import com.devzakaria.disturbme.core.model.Strictness
import com.devzakaria.disturbme.core.model.Waqt
import java.time.Instant

/**
 * One Cover screen in progress. Time is measured two ways on purpose:
 * - [startElapsed] (elapsedRealtime) cannot be moved by changing the phone's clock, so it is the truth while the
 *   phone stays on (P5.7, time-change protection);
 * - [startWall] is only used after a reboot, when elapsedRealtime restarts from zero.
 */
data class CoverSession(
    val ruleId: Long,
    val ruleName: String,
    val occurrenceKey: String,
    val waqt: Waqt?,
    val startElapsed: Long,
    val startWall: Instant,
    val durationMillis: Long,
    val message: CoverMessage,
    val look: CoverLook,
    val strictness: Strictness,
    val emergencyEnabled: Boolean,
    val emergencyUnlockMinutes: Int,
    val endAction: CoverEndAction,
    val allowedPackages: List<String>,
    /**
     * Apps this cover blocks. Empty: the whole phone (prayer). Otherwise only these (an app limit, a focus block of
     * chosen apps): the cover shows while one of them is open and steps aside for everything else (P5.13, P5.14).
     */
    val scopePackages: List<String> = emptyList(),
    /** While > now (elapsed), the cover is stepped aside (Emergency unlock, a call, an allowed app). */
    val pausedUntilElapsed: Long = 0,
    /** The timer ended and the end action (check-in) is waiting for an answer. */
    val awaitingCheckIn: Boolean = false,
)

/** Pure timing rules for a [CoverSession]. */
object CoverTiming {
    /**
     * Milliseconds left. If [nowElapsed] is smaller than the start, the phone rebooted: fall back to the wall
     * clock (a reboot already ended the old alarms, so a little drift here is acceptable).
     */
    fun remainingMillis(session: CoverSession, nowElapsed: Long, nowWall: Instant): Long {
        val used = if (nowElapsed >= session.startElapsed) {
            nowElapsed - session.startElapsed
        } else {
            (nowWall.toEpochMilli() - session.startWall.toEpochMilli()).coerceAtLeast(0)
        }
        return (session.durationMillis - used).coerceAtLeast(0)
    }

    fun isPaused(session: CoverSession, nowElapsed: Long): Boolean = nowElapsed < session.pausedUntilElapsed

    /**
     * When two covers overlap, keep one: the one that ends later wins, so a short app-limit cover never cuts a
     * prayer cover short (P5.17).
     */
    fun pickLaterEnding(
        current: CoverSession,
        incoming: CoverSession,
        nowElapsed: Long,
        nowWall: Instant,
    ): CoverSession = if (remainingMillis(incoming, nowElapsed, nowWall) >
        remainingMillis(current, nowElapsed, nowWall)
    ) {
        incoming
    } else {
        current
    }
}
