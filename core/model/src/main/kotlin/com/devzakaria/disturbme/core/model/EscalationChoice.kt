package com.devzakaria.disturbme.core.model

/**
 * The escalation options a user picks per rule (P7.10): what happens if they ignore the first disturb.
 * Feature plan: Notification, then 2 minutes later Alarm, then 5 minutes later Cover screen.
 */
enum class EscalationChoice(val steps: List<EscalationStep>, val available: Boolean = true) {
    /** Only the rule's own steps. */
    NONE(emptyList()),

    /** If the notification is ignored, cover the screen 5 minutes later. */
    THEN_COVER(listOf(EscalationStep(DisturbType.COVER_SCREEN, COVER_AFTER))),

    /** Notification, Alarm 2 min later, Cover 5 min after that. The Alarm type arrives in v1.1. */
    THEN_ALARM_THEN_COVER(
        listOf(EscalationStep(DisturbType.ALARM, ALARM_AFTER), EscalationStep(DisturbType.COVER_SCREEN, COVER_AFTER)),
        available = false,
    ),
    ;

    companion object {
        /** The choice a stored chain matches; a custom chain reads as the closest shape. */
        fun of(steps: List<EscalationStep>): EscalationChoice = when {
            steps.isEmpty() -> NONE
            steps.any { it.type == DisturbType.ALARM } -> THEN_ALARM_THEN_COVER
            else -> THEN_COVER
        }
    }
}

private const val ALARM_AFTER = 2
private const val COVER_AFTER = 5
