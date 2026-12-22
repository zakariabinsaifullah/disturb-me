package com.devzakaria.disturbme.engine.monitor

import com.devzakaria.disturbme.core.model.Rule
import com.devzakaria.disturbme.core.model.Trigger
import java.time.Duration
import java.time.Instant
import java.time.LocalDate

enum class LimitKind { CONTINUOUS, DAILY }

/** What the floating timer shows: the time left before the nearest limit of the app on screen (P12.9). */
data class TimerReading(val ruleId: Long, val kind: LimitKind, val leftMillis: Long)

/** Something the monitor should act on after a tick. */
sealed interface LimitEvent {
    /** A stretch of using one app ended (saved to the usage log). */
    data class SessionEnded(val packageName: String, val start: Instant, val end: Instant) : LimitEvent

    /** [minutesLeft] minutes before a limit (P6.7). */
    data class Warning(val ruleId: Long, val kind: LimitKind, val minutesLeft: Int) : LimitEvent

    /**
     * The limit is reached and the group's app is on screen: block it now. For daily limits this repeats every
     * time the user comes back to the group's apps after a cooldown.
     */
    data class LimitReached(val ruleId: Long, val kind: LimitKind) : LimitEvent
}

/**
 * Counts app time for app-limit rules (P6.3–P6.8). Fed once a second by the monitor; knows nothing about
 * Android, so every rule here is unit-tested.
 *
 * - **Continuous**: time in the rule's apps without a break. Switching between apps of the same group does not
 *   reset it; only staying away for the rule's reset gap does (so quick leaving and coming back doesn't cheat).
 * - **Daily**: total time today in the group's apps; resets at local midnight.
 * - Time while a cover is on screen doesn't count as using the app.
 */
class LimitTracker(
    rules: List<Rule>,
    private var today: LocalDate,
    /** Today's totals already saved before the tracker started (from the usage log). */
    savedToday: Map<String, Long> = emptyMap(),
) {
    private class Group(val rule: Rule, val trigger: Trigger.AppLimit) {
        var continuousMillis = 0L
        var awayMillis = 0L
        val warned = mutableSetOf<Pair<LimitKind, Int>>()
        var continuousTripped = false
        var wasInGroup = false
    }

    private var groups = groupsOf(rules)
    private val dailyMillis = savedToday.toMutableMap()
    private var current: String? = null
    private var currentStart: Instant? = null

    /** Today's time per app, including the session in progress. */
    val todayMillis: Map<String, Long> get() = dailyMillis.toMap()

    /** Swaps in edited rules, keeping counters for rules that still exist. */
    fun updateRules(rules: List<Rule>) {
        val old = groups.associateBy { it.rule.id }
        groups = groupsOf(rules).map { g ->
            old[g.rule.id]?.let { prev ->
                g.continuousMillis = prev.continuousMillis
                g.awayMillis = prev.awayMillis
                g.wasInGroup = prev.wasInGroup
                g.warned += prev.warned
            }
            g
        }
    }

    /**
     * One tick: [foreground] was on screen for the last [elapsedMillis]. [activeRuleIds] are the rules allowed to
     * warn or block right now (day, active hours, pauses). [covered] means a cover hid the app.
     */
    fun tick(
        now: Instant,
        date: LocalDate,
        foreground: String?,
        elapsedMillis: Long,
        activeRuleIds: Set<Long>,
        covered: Boolean = false,
    ): List<LimitEvent> {
        val events = mutableListOf<LimitEvent>()
        if (date != today) startNewDay(date, now, events)
        val using = foreground.takeUnless { covered }
        trackSession(using, now, events)
        if (using != null) dailyMillis[using] = (dailyMillis[using] ?: 0L) + elapsedMillis
        groups.forEach { g -> events += tickGroup(g, using, elapsedMillis, g.rule.id in activeRuleIds) }
        return events
    }

    /**
     * The timer for [foreground]: among the [activeRuleIds] limits that cover it and asked for a timer, the one
     * that runs out first. Null when no such limit applies (the bubble hides).
     */
    fun timerFor(foreground: String?, activeRuleIds: Set<Long>): TimerReading? {
        if (foreground == null) return null
        return groups
            .filter { it.trigger.showTimer && it.rule.id in activeRuleIds && foreground in it.trigger.packages }
            .flatMap { g ->
                val used = g.trigger.packages.sumOf { dailyMillis[it] ?: 0L }
                listOfNotNull(
                    g.trigger.continuousLimitMinutes?.let { it * MINUTE - g.continuousMillis }
                        ?.let { TimerReading(g.rule.id, LimitKind.CONTINUOUS, it.coerceAtLeast(0)) },
                    g.trigger.dailyLimitMinutes?.let { it * MINUTE - used }
                        ?.let { TimerReading(g.rule.id, LimitKind.DAILY, it.coerceAtLeast(0)) },
                )
            }
            .minByOrNull { it.leftMillis }
    }

    /** Closes the session in progress (screen off, monitor stopping). */
    fun flush(now: Instant): List<LimitEvent> = buildList { trackSession(null, now, this) }

    private fun tickGroup(g: Group, using: String?, elapsed: Long, active: Boolean): List<LimitEvent> {
        val inGroup = using != null && using in g.trigger.packages
        if (!inGroup) {
            g.awayMillis += elapsed
            if (g.awayMillis >= g.trigger.resetGapMinutes * MINUTE) resetContinuous(g)
            g.wasInGroup = false
        } else {
            val entered = !g.wasInGroup
            g.wasInGroup = true
            g.awayMillis = 0
            g.continuousMillis += elapsed
            if (active) return limitEvents(g, entered)
        }
        return emptyList()
    }

    private fun limitEvents(g: Group, enteredGroup: Boolean): List<LimitEvent> = buildList {
        g.trigger.continuousLimitMinutes?.let { limit ->
            val left = limit * MINUTE - g.continuousMillis
            addWarnings(g, LimitKind.CONTINUOUS, left)
            if (left <= 0 && !g.continuousTripped) {
                g.continuousTripped = true
                add(LimitEvent.LimitReached(g.rule.id, LimitKind.CONTINUOUS))
                // After the cooldown the user gets a fresh stretch.
                resetContinuous(g)
                return@buildList
            }
        }
        g.trigger.dailyLimitMinutes?.let { limit ->
            val left = limit * MINUTE - g.trigger.packages.sumOf { dailyMillis[it] ?: 0L }
            addWarnings(g, LimitKind.DAILY, left)
            if (left <= 0 &&
                enteredGroupOrFirst(g, enteredGroup)
            ) {
                add(LimitEvent.LimitReached(g.rule.id, LimitKind.DAILY))
            }
        }
    }

    /** Daily blocks fire once when the limit is crossed, then again each time the user comes back to the apps. */
    private fun enteredGroupOrFirst(g: Group, entered: Boolean): Boolean {
        val first = (LimitKind.DAILY to 0) !in g.warned
        g.warned += LimitKind.DAILY to 0
        return first || entered
    }

    private fun MutableList<LimitEvent>.addWarnings(g: Group, kind: LimitKind, leftMillis: Long) {
        g.trigger.warningMinutes.forEach { w ->
            if (leftMillis in 1..w * MINUTE && (kind to w) !in g.warned) {
                g.warned += kind to w
                add(LimitEvent.Warning(g.rule.id, kind, w))
            }
        }
    }

    private fun resetContinuous(g: Group) {
        g.continuousMillis = 0
        g.continuousTripped = false
        g.warned.removeAll { it.first == LimitKind.CONTINUOUS }
    }

    private fun trackSession(pkg: String?, now: Instant, events: MutableList<LimitEvent>) {
        if (pkg == current) return
        val start = currentStart
        val prev = current
        if (prev != null && start != null && now.isAfter(start)) events += LimitEvent.SessionEnded(prev, start, now)
        current = pkg
        currentStart = if (pkg != null) now else null
    }

    private fun startNewDay(date: LocalDate, now: Instant, events: MutableList<LimitEvent>) {
        trackSession(null, now, events) // the usage log splits sessions at midnight itself
        today = date
        dailyMillis.clear()
        groups.forEach { g -> g.warned.removeAll { it.first == LimitKind.DAILY } }
    }

    private companion object {
        val MINUTE = Duration.ofMinutes(1).toMillis()

        fun groupsOf(rules: List<Rule>) = rules.mapNotNull { r ->
            (r.trigger as? Trigger.AppLimit)?.let { Group(r, it) }
        }
    }
}
