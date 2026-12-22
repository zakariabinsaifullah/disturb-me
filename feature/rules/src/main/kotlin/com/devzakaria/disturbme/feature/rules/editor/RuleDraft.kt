package com.devzakaria.disturbme.feature.rules.editor

import com.devzakaria.disturbme.core.model.ActiveDays
import com.devzakaria.disturbme.core.model.ActiveHours
import com.devzakaria.disturbme.core.model.AlarmConfig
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
enum class DraftProblem { NO_PRAYERS, NO_APPS, NO_LIMIT, NO_DISTURB, NO_ALARM_PRAYERS, NO_DAYS, NO_NAME }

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
    /** P12.9: the floating timer over the limited apps. */
    val showTimer: Boolean = false,
    // Schedule: empty packages = the whole phone
    val startMinute: Int = DEFAULT_START,
    val endMinute: Int = DEFAULT_END,
    /** P12.11: 25 min focus, 5 min break, through the window (needs the cover). */
    val pomodoro: Boolean = false,
    // How it disturbs. For app limits, [notify] means the warnings before the limit.
    val notify: Boolean = true,
    /** Offset of the notification step for app limits and schedules (prayer uses [remindBeforeMinutes]). */
    val notifyOffsetMinutes: Int = 0,
    val cover: Boolean = true,
    /** Ring an Alarm (prayer and focus rules; not app limits, which already cover the app). */
    val alarm: Boolean = false,
    /** Prayers that ring; Fajr by default (the wake-up). Only those also in [waqts] count. */
    val alarmWaqts: Set<Waqt> = setOf(Waqt.FAJR),
    /** Minutes before the prayer the Alarm rings; 0 = at the time. */
    val alarmBeforeMinutes: Int = 0,
    val alarmConfig: AlarmConfig = AlarmConfig(),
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

    /** Whether this kind of rule can ring an Alarm. */
    val canAlarm: Boolean get() = kind != TriggerKind.APP_LIMIT

    private val alarmOn: Boolean get() = alarm && canAlarm

    /** The prayers that will actually ring, in prayer order. */
    val ringingWaqts: List<Waqt> get() = Waqt.entries.filter { it in waqts && it in alarmWaqts }

    /** Whether anything rings at all: an Alarm step, or an Alarm in the escalation chain. */
    val rings: Boolean get() = alarmOn || (canEscalate && escalation == EscalationChoice.THEN_ALARM_THEN_COVER)

    /** Escalation only from a gentle start without a cover of its own (P7.10). */
    val canEscalate: Boolean get() = notify && !cover

    val problems: List<DraftProblem>
        get() = buildList {
            if (kind == TriggerKind.PRAYER && waqts.isEmpty()) add(DraftProblem.NO_PRAYERS)
            if (kind == TriggerKind.APP_LIMIT && packages.isEmpty()) add(DraftProblem.NO_APPS)
            if (kind == TriggerKind.APP_LIMIT && continuousMinutes == null && dailyMinutes == null) {
                add(DraftProblem.NO_LIMIT)
            }
            if (!notify && !cover && !alarmOn) add(DraftProblem.NO_DISTURB)
            // Only when prayers are picked at all: otherwise NO_PRAYERS already says it.
            val prayerAlarm = alarmOn && kind == TriggerKind.PRAYER
            if (prayerAlarm && waqts.isNotEmpty() && ringingWaqts.isEmpty()) add(DraftProblem.NO_ALARM_PRAYERS)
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
            alarm = alarmConfig,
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
                showTimer = showTimer,
            )
        }

        TriggerKind.SCHEDULE -> Trigger.Schedule(ActiveHours(startMinute, endMinute), packages, pomodoro && cover)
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
        if (alarmOn) {
            when (kind) {
                TriggerKind.PRAYER -> ringingWaqts.forEach {
                    add(DisturbStep(DisturbType.ALARM, -alarmBeforeMinutes, it))
                }

                else -> add(DisturbStep(DisturbType.ALARM)) // Focus: when the window starts.
            }
        }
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

        /** Fajr wake-up (P12.3): a prayer rule that only rings an Alarm at Fajr, Normal strictness. */
        fun fajrWakeUp(defaultName: String) = new(TriggerKind.PRAYER, defaultName).copy(
            waqts = setOf(Waqt.FAJR),
            notify = false,
            cover = false,
            alarm = true,
            alarmWaqts = setOf(Waqt.FAJR),
        )

        fun from(rule: Rule): RuleDraft {
            val notification = rule.steps.filter { it.type == DisturbType.NOTIFICATION }
            val alarms = rule.steps.filter { it.type == DisturbType.ALARM }
            val base = RuleDraft(
                kind = rule.trigger.kind,
                name = rule.name,
                notify = notification.isNotEmpty() ||
                    (rule.trigger as? Trigger.AppLimit)?.warningMinutes?.isNotEmpty() == true,
                notifyOffsetMinutes = notification.minOfOrNull { it.offsetMinutes } ?: 0,
                cover = rule.steps.any { it.type == DisturbType.COVER_SCREEN },
                alarm = alarms.isNotEmpty(),
                alarmBeforeMinutes = alarms.maxOfOrNull { -it.offsetMinutes }?.coerceAtLeast(0) ?: 0,
                alarmConfig = rule.alarm,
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
                is Trigger.Prayer -> base.copy(
                    waqts = t.waqts,
                    // A step without a prayer rings for every prayer in the rule.
                    alarmWaqts = alarms.flatMap { s -> s.waqt?.let(::listOf) ?: t.waqts }.toSet()
                        .ifEmpty { setOf(Waqt.FAJR) },
                )

                is Trigger.AppLimit -> base.copy(
                    packages = t.packages,
                    continuousMinutes = t.continuousLimitMinutes,
                    dailyMinutes = t.dailyLimitMinutes,
                    cooldownMinutes = t.cooldownMinutes,
                    showTimer = t.showTimer,
                )

                is Trigger.Schedule -> base.copy(
                    packages = t.blockedPackages,
                    startMinute = t.window.startMinute,
                    endMinute = t.window.endMinute,
                    pomodoro = t.pomodoro,
                )
            }
        }
    }
}
