package com.devzakaria.disturbme.core.model

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/** When a rule fires. New rule types are new subclasses; everything else about a rule stays the same. */
@Serializable
sealed interface Trigger {
    /** Fires around prayer times (calculated in Phase 4). */
    @Serializable
    @SerialName("prayer")
    data class Prayer(
        val waqts: Set<Waqt> = Waqt.entries.toSet(),
        /** On Fridays, Dhuhr is replaced by Jumu'ah. */
        val jumuah: Boolean = false,
    ) : Trigger

    /**
     * Fires when one app, or a group of apps sharing one limit, is used too much.
     * At least one of [continuousLimitMinutes] and [dailyLimitMinutes] must be set.
     */
    @Serializable
    @SerialName("app_limit")
    data class AppLimit(
        val packages: List<String>,
        /** "30 minutes at a time". */
        val continuousLimitMinutes: Int? = null,
        /** "1 hour total per day". */
        val dailyLimitMinutes: Int? = null,
        /** The continuous timer resets only after the user stays away this long. */
        val resetGapMinutes: Int = DEFAULT_RESET_GAP_MINUTES,
        /** How long the app stays covered once the limit hits. */
        val cooldownMinutes: Int = DEFAULT_COOLDOWN_MINUTES,
        /** Minutes before the limit at which to warn. */
        val warningMinutes: List<Int> = DEFAULT_WARNING_MINUTES,
        /** P12.9: a small timer floats over the apps showing the time left. Off by default. */
        val showTimer: Boolean = false,
    ) : Trigger {
        init {
            require(packages.isNotEmpty()) { "An app limit needs at least one app" }
            require(continuousLimitMinutes != null || dailyLimitMinutes != null) { "Set a continuous or daily limit" }
        }
    }

    /**
     * Fires inside a fixed time window (study, sleep). Empty [blockedPackages] blocks the whole phone.
     * [pomodoro] (P12.11): inside the window, 25 minutes covered, then a 5-minute break, repeated.
     */
    @Serializable
    @SerialName("schedule")
    data class Schedule(
        val window: ActiveHours,
        val blockedPackages: List<String> = emptyList(),
        val pomodoro: Boolean = false,
    ) : Trigger

    companion object {
        const val DEFAULT_RESET_GAP_MINUTES = 5
        const val DEFAULT_COOLDOWN_MINUTES = 15

        /** Warn 5 minutes and 1 minute before the limit. */
        val DEFAULT_WARNING_MINUTES = listOf(5, 1)
    }
}

/** The kind of trigger, for grouping and filtering without unpacking it. */
enum class TriggerKind { PRAYER, APP_LIMIT, SCHEDULE }

val Trigger.kind: TriggerKind
    get() = when (this) {
        is Trigger.Prayer -> TriggerKind.PRAYER
        is Trigger.AppLimit -> TriggerKind.APP_LIMIT
        is Trigger.Schedule -> TriggerKind.SCHEDULE
    }
