package com.devzakaria.disturbme.engine.scheduler

import com.devzakaria.disturbme.core.data.repository.RuleRepository
import com.devzakaria.disturbme.core.data.repository.ScheduleRepository
import com.devzakaria.disturbme.core.data.repository.ScheduledAlarm
import com.devzakaria.disturbme.core.data.repository.SettingsRepository
import com.devzakaria.disturbme.core.model.time.DmClock
import com.devzakaria.disturbme.engine.prayer.PrayerTimesCalculator
import com.devzakaria.disturbme.engine.rules.DisturbScheduler
import com.devzakaria.disturbme.engine.rules.PlannedDisturb
import java.time.Instant
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

/**
 * Makes the alarms match the rules: works out what should be scheduled for the next 48 hours, cancels what no
 * longer should be, and sets what is missing. Safe to call any time and as often as needed (boot, time change,
 * rule edit, settings change, every 12 hours).
 *
 * Escalation alarms (level > 0) are left alone: they belong to a disturb already shown.
 */
@Singleton
class ScheduleSync @Inject constructor(
    private val rules: RuleRepository,
    private val settings: SettingsRepository,
    private val schedule: ScheduleRepository,
    private val upcoming: UpcomingDisturbs,
    private val calculator: PrayerTimesCalculator,
    private val alarms: AlarmSetter,
    private val clock: DmClock,
) : DisturbScheduler {
    private val mutex = Mutex()

    /**
     * [alarmsWereCleared]: Android drops every alarm on reboot (and on app update), but our record survives.
     * Then nothing in the record can be trusted, so everything is set again.
     */
    suspend fun resync(alarmsWereCleared: Boolean = false): SyncResult = mutex.withLock {
        val now = clock.zonedNow()
        val prayer = settings.current().prayer
        val desired = upcoming.plan(rules.getEnabledRules(), now) { date ->
            prayer.location?.let { calculator.calculate(date, it, prayer) }
        }.associateBy { it.requestCode() }

        if (alarmsWereCleared) restoreFollowUps(now.toInstant())
        val existing = schedule.all()
        val canBeExact = alarms.canBeExact()
        // Own steps that are gone, already past, or were set inexact and could now be exact.
        val stale = existing.filter { a ->
            a.disturb.escalationLevel == 0 &&
                (a.requestCode !in desired || desired[a.requestCode] != a.disturb || (!a.exact && canBeExact))
        }
        stale.forEach { alarms.cancel(it.requestCode) }
        schedule.remove(stale.map { it.requestCode })

        val kept = existing.map { it.requestCode }.toSet() - stale.map { it.requestCode }.toSet()
        val added = desired.filterKeys { it !in kept }.map { (code, disturb) ->
            ScheduledAlarm(code, disturb, exact = alarms.set(disturb, code))
        }
        schedule.save(added)
        SyncResult(scheduled = desired.size, added = added.size, removed = stale.size, exact = canBeExact)
    }

    /**
     * After Android dropped our alarms: the rule's own steps are rebuilt by the plan below, but escalations and
     * snoozes (level != 0) exist only in our record, so set the ones still to come again instead of forgetting
     * them. Otherwise a later "Okay" can't find the escalation to cancel, and the cover comes anyway.
     */
    private suspend fun restoreFollowUps(now: Instant) {
        val record = schedule.all()
        val (followUps, own) = record.partition { it.disturb.escalationLevel != 0 }
        val (upcoming, past) = followUps.partition { it.disturb.at.isAfter(now) }
        (own + past).forEach { alarms.cancel(it.requestCode) }
        schedule.remove((own + past).map { it.requestCode })
        schedule.save(upcoming.map { it.copy(exact = alarms.set(it.disturb, it.requestCode)) })
    }

    /** Escalation chain from the dispatcher: replace any earlier chain for the same firing, then set it. */
    override suspend fun schedule(disturbs: List<PlannedDisturb>) = mutex.withLock {
        disturbs.groupBy {
            it.ruleId to it.occurrenceKey
        }.keys.forEach { (rule, key) -> cancelEscalationLocked(rule, key) }
        val added = disturbs.map { ScheduledAlarm(it.requestCode(), it, exact = alarms.set(it, it.requestCode())) }
        schedule.save(added)
    }

    override suspend fun cancelEscalation(ruleId: Long, occurrenceKey: String) = mutex.withLock {
        cancelEscalationLocked(ruleId, occurrenceKey)
    }

    /**
     * P9.2 watchdog: if any future alarm in our record is gone from Android, rebuild them all.
     * Returns how many were missing (0 when everything was in place).
     */
    suspend fun heal(): Int {
        val now = clock.now()
        val missing = AlarmAudit.missing(schedule.all(), now, alarms::isSet)
        if (missing.isNotEmpty()) resync(alarmsWereCleared = true) else resync()
        return missing.size
    }

    /** Called when an alarm has fired: it is no longer pending. */
    suspend fun markFired(disturb: PlannedDisturb) = mutex.withLock { schedule.remove(listOf(disturb.requestCode())) }

    private suspend fun cancelEscalationLocked(ruleId: Long, occurrenceKey: String) {
        val chain = schedule.escalations(ruleId, occurrenceKey)
        chain.forEach { alarms.cancel(it.requestCode) }
        schedule.remove(chain.map { it.requestCode })
    }
}

data class SyncResult(val scheduled: Int, val added: Int, val removed: Int, val exact: Boolean)
