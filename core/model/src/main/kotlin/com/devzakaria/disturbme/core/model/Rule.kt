package com.devzakaria.disturbme.core.model

import java.time.Instant

/**
 * One interruption the user chose in advance: *when* it fires ([trigger]), *how* it disturbs ([steps]) and
 * *how hard* it is to dismiss ([strictness]).
 */
data class Rule(
    val id: Long = NEW_ID,
    val name: String,
    val trigger: Trigger,
    val steps: List<DisturbStep>,
    val strictness: Strictness = Strictness.NORMAL,
    val activeDays: ActiveDays = ActiveDays.EVERY_DAY,
    /** Extra limit on when the rule applies (e.g. app limit only 9–5). Null means all day. */
    val activeHours: ActiveHours? = null,
    val enabled: Boolean = true,
    val cover: CoverScreenConfig = CoverScreenConfig(),
    val escalation: List<EscalationStep> = emptyList(),
    /** How the Alarm sounds, for rules with an Alarm step or an Alarm in their escalation. */
    val alarm: AlarmConfig = AlarmConfig(),
    /** The rule is paused until this moment (a per-rule pause). */
    val pausedUntil: Instant? = null,
    val createdAt: Instant = Instant.EPOCH,
) {
    init {
        require(name.isNotBlank()) { "A rule needs a name" }
        require(steps.isNotEmpty()) { "A rule needs at least one disturb step" }
    }

    val disturbTypes: Set<DisturbType> get() = steps.map { it.type }.toSet()

    companion object {
        const val NEW_ID = 0L
    }
}
