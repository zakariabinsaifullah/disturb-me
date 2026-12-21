package com.devzakaria.disturbme.feature.rules.editor

import com.devzakaria.disturbme.core.model.ActiveDays
import com.devzakaria.disturbme.core.model.ActiveHours
import com.devzakaria.disturbme.core.model.CoverLook
import com.devzakaria.disturbme.core.model.CoverMessage
import com.devzakaria.disturbme.core.model.CoverScreenConfig
import com.devzakaria.disturbme.core.model.DisturbStep
import com.devzakaria.disturbme.core.model.DisturbType
import com.devzakaria.disturbme.core.model.EscalationChoice
import com.devzakaria.disturbme.core.model.Rule
import com.devzakaria.disturbme.core.model.Strictness
import com.devzakaria.disturbme.core.model.Trigger
import com.devzakaria.disturbme.core.model.TriggerKind
import com.devzakaria.disturbme.core.model.Waqt
import com.devzakaria.disturbme.core.model.kind

/** What is wrong with a draft, in the order the user should fix it. */
enum class DraftProblem { NO_PRAYERS, NO_APPS, NO_LIMIT, NO_DISTURB, NO_DAYS, NO_NAME }

/**
 * Everything the create and edit screens change, flat and easy to bind (P8.10, P8.11). [base] keeps what the
 * editor does not show (cover message, look, active hours, pause), so editing never loses it.
 */
data class RuleDraft(
    val kind: TriggerKind,
    val name: String = "",
    // Prayer
    val waqts: Set<Waqt> = Waqt.entries.toSet(),
    /** Minutes before the prayer for the reminder notification; 0 = at the time. */
    val remindBeforeMinutes: Int = DEFAULT_REMIND_BEFORE,
    val coverMinutes: Int = DEFAULT_COVER_MINUTES,
    // App limit
    val packages: List<String> = emptyList(),
    val continuousMinutes: Int? = DEFAULT_CONTINUOUS,
    val dailyMinutes: Int? = null,
    val cooldownMinutes: Int = Trigger.DEFAULT_COOLDOWN_MINUTES,
    // Schedule: empty packages = the whole phone
    val startMinute: Int = DEFAULT_START,
    val endMinute: Int = DEFAULT_END,
    // How it disturbs. For app limits, [notify] means the warnings before the limit.
    val notify: Boolean = true,
    /** Offset of the notification step for app limits and schedules (prayer uses [remindBeforeMinutes]). */
    val notifyOffsetMinutes: Int = 0,
    val cover: Boolean = true,
    // How strict
    val strictness: Strictness = Strictness.NORMAL,
    val emergencyEnabled: Boolean = true,
    val emergencyUnlockMinutes: Int = DEFAULT_UNLOCK,
    val escalation: EscalationChoice = EscalationChoice.NONE,
    // When
    val days: ActiveDays = ActiveDays.EVERY_DAY,
    val base: Rule? = null,
) {
    val isNew: Boolean get() = base == null || base.id == Rule.NEW_ID

    /** Escalation only from a gentle start without a cover of its own (P7.10). */
    val canEscalate: Boolean get() = notify && !cover

    val problems: List<DraftProblem>
        get() = buildList {
            if (kind == TriggerKind.PRAYER && waqts.isEmpty()) add(DraftProblem.NO_PRAYERS)
            if (kind == TriggerKind.APP_LIMIT && packages.isEmpty()) add(DraftProblem.NO_APPS)
            if (kind == TriggerKind.APP_LIMIT && continuousMinutes == null && dailyMinutes == null) {
                add(DraftProblem.NO_LIMIT)
            }
            if (!notify && !cover) add(DraftProblem.NO_DISTURB)
            if (days == ActiveDays.NONE) add(DraftProblem.NO_DAYS)
            if (name.isBlank()) add(DraftProblem.NO_NAME)
        }

    val isValid: Boolean get() = problems.isEmpty()

    /** The rule this draft describes. Call only when [isValid]. */
    fun toRule(): Rule {
        val template = base ?: Rule(name = name.trim(), trigger = trigger(), steps = steps())
        return template.copy(
            name = name.trim(),
            trigger = trigger(),
            steps = steps(),
            strictness = strictness,
            activeDays = days,
            cover = (base?.cover ?: defaultCover()).copy(
                durationMinutes = coverMinutes.coerceIn(1, CoverScreenConfig.MAX_DURATION_MINUTES),
                emergencyEnabled = emergencyEnabled,
                emergencyUnlockMinutes = emergencyUnlockMinutes,
            ),
            escalation = if (canEscalate) escalation.steps else emptyList(),
        )
    }

    private fun trigger(): Trigger = when (kind) {
        TriggerKind.PRAYER -> Trigger.Prayer(
            waqts = waqts,
            jumuah = (base?.trigger as? Trigger.Prayer)?.jumuah ?: false,
        )

        TriggerKind.APP_LIMIT -> {
            val old = base?.trigger as? Trigger.AppLimit
            Trigger.AppLimit(
                packages = packages,
                continuousLimitMinutes = continuousMinutes,
                dailyLimitMinutes = dailyMinutes,
                resetGapMinutes = old?.resetGapMinutes ?: Trigger.DEFAULT_RESET_GAP_MINUTES,
                cooldownMinutes = cooldownMinutes,
                warningMinutes = when {
                    !notify -> emptyList()
                    else -> old?.warningMinutes?.ifEmpty { null } ?: Trigger.DEFAULT_WARNING_MINUTES
                },
            )
        }

        TriggerKind.SCHEDULE -> Trigger.Schedule(ActiveHours(startMinute, endMinute), packages)
    }

    private fun steps(): List<DisturbStep> = buildList {
        if (notify) {
            val offset = when {
                kind == TriggerKind.PRAYER -> -remindBeforeMinutes

                // Without a cover, the limit itself needs a "Time's up" notification (warnings come from the trigger).
                kind == TriggerKind.APP_LIMIT && !cover -> 0

                else -> notifyOffsetMinutes
            }
            add(DisturbStep(DisturbType.NOTIFICATION, offset))
        }
        if (cover) add(DisturbStep(DisturbType.COVER_SCREEN))
    }

    private fun defaultCover() = when (kind) {
        TriggerKind.PRAYER -> CoverScreenConfig()
        TriggerKind.APP_LIMIT -> CoverScreenConfig(message = CoverMessage.BuiltIn("limit_break"), look = CoverLook.DARK)
        TriggerKind.SCHEDULE -> CoverScreenConfig(message = CoverMessage.BuiltIn("focus_time"), look = CoverLook.DARK)
    }

    companion object {
        const val DEFAULT_REMIND_BEFORE = 10
        const val DEFAULT_COVER_MINUTES = 10
        const val DEFAULT_CONTINUOUS = 30
        const val DEFAULT_START = 20 * 60
        const val DEFAULT_END = 22 * 60
        const val DEFAULT_UNLOCK = 5
        const val APP_LIMIT_WARN_BEFORE = 5

        /** A fresh draft for a new rule of [kind]; app limits start Easy, the rest Normal. */
        fun new(kind: TriggerKind, defaultName: String) = RuleDraft(
            kind = kind,
            name = defaultName,
            strictness = if (kind == TriggerKind.APP_LIMIT) Strictness.EASY else Strictness.NORMAL,
            days = if (kind == TriggerKind.SCHEDULE) ActiveDays.SAT_TO_THU else ActiveDays.EVERY_DAY,
            notifyOffsetMinutes = if (kind == TriggerKind.APP_LIMIT) -APP_LIMIT_WARN_BEFORE else 0,
        )

        fun from(rule: Rule): RuleDraft {
            val notification = rule.steps.filter { it.type == DisturbType.NOTIFICATION }
            val base = RuleDraft(
                kind = rule.trigger.kind,
                name = rule.name,
                notify = notification.isNotEmpty() ||
                    (rule.trigger as? Trigger.AppLimit)?.warningMinutes?.isNotEmpty() == true,
                notifyOffsetMinutes = notification.minOfOrNull { it.offsetMinutes } ?: 0,
                cover = rule.steps.any { it.type == DisturbType.COVER_SCREEN },
                remindBeforeMinutes =
                    notification.maxOfOrNull { -it.offsetMinutes }?.coerceAtLeast(0) ?: DEFAULT_REMIND_BEFORE,
                coverMinutes = rule.cover.durationMinutes,
                strictness = rule.strictness,
                emergencyEnabled = rule.cover.emergencyEnabled,
                emergencyUnlockMinutes = rule.cover.emergencyUnlockMinutes,
                escalation = EscalationChoice.of(rule.escalation),
                days = rule.activeDays,
                base = rule,
            )
            return when (val t = rule.trigger) {
                is Trigger.Prayer -> base.copy(waqts = t.waqts)

                is Trigger.AppLimit -> base.copy(
                    packages = t.packages,
                    continuousMinutes = t.continuousLimitMinutes,
                    dailyMinutes = t.dailyLimitMinutes,
                    cooldownMinutes = t.cooldownMinutes,
                )

                is Trigger.Schedule -> base.copy(
                    packages = t.blockedPackages,
                    startMinute = t.window.startMinute,
                    endMinute = t.window.endMinute,
                )
            }
        }
    }
}
