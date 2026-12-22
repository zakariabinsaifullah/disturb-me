package com.devzakaria.disturbme.engine.disturb

import com.devzakaria.disturbme.core.model.DisturbType
import com.devzakaria.disturbme.core.model.Rule
import com.devzakaria.disturbme.core.model.Trigger
import com.devzakaria.disturbme.core.model.time.DmClock
import com.devzakaria.disturbme.engine.disturb.alarm.AlarmController
import com.devzakaria.disturbme.engine.disturb.cover.CoverController
import com.devzakaria.disturbme.engine.rules.DisturbPerformer
import com.devzakaria.disturbme.engine.rules.OccurrenceKey
import com.devzakaria.disturbme.engine.rules.PlannedDisturb
import javax.inject.Inject

/**
 * P8.13 "Test this rule now": shows the rule's strongest disturb so the user sees what they set up. A cover
 * runs 10 seconds and an Alarm rings 15; nothing is logged, checked in or escalated (the occurrence key is a
 * preview key).
 */
class DisturbPreview @Inject constructor(
    private val cover: CoverController,
    private val alarm: AlarmController,
    private val performer: DisturbPerformer,
    private val clock: DmClock,
) {
    /** Shows a preview of a saved [rule]. Returns false if a cover was wanted but can't be drawn. */
    suspend fun show(rule: Rule): Boolean {
        val waqt = (rule.trigger as? Trigger.Prayer)?.waqts?.minOrNull()
        // The strongest disturb the rule has (an escalation's Alarm counts too).
        val type = when {
            DisturbType.COVER_SCREEN in rule.disturbTypes -> DisturbType.COVER_SCREEN
            DisturbType.ALARM in rule.disturbTypes + rule.escalation.map { it.type } -> DisturbType.ALARM
            else -> DisturbType.NOTIFICATION
        }
        val disturb = PlannedDisturb(rule.id, type, clock.now(), OccurrenceKey.preview(waqt))
        return when (type) {
            DisturbType.COVER_SCREEN -> cover.start(rule, disturb, preview = true)
            DisturbType.ALARM -> alarm.start(rule, disturb, preview = true) || notifyInstead(disturb)
            else -> notifyInstead(disturb)
        }
    }

    /** A notification, or what an Alarm falls back to when it can't ring. */
    private suspend fun notifyInstead(disturb: PlannedDisturb): Boolean {
        performer.perform(disturb.copy(type = DisturbType.NOTIFICATION))
        return true
    }
}
