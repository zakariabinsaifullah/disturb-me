package com.devzakaria.disturbme.core.data.repository

import com.devzakaria.disturbme.core.database.dao.ActivityDao
import com.devzakaria.disturbme.core.database.entity.DisturbLogEntity
import com.devzakaria.disturbme.core.database.entity.EmergencyEventEntity
import com.devzakaria.disturbme.core.database.entity.SnoozeEventEntity
import com.devzakaria.disturbme.core.model.DisturbLogEntry
import com.devzakaria.disturbme.core.model.DisturbOutcome
import com.devzakaria.disturbme.core.model.DisturbType
import com.devzakaria.disturbme.core.model.EmergencyEvent
import com.devzakaria.disturbme.core.model.EmergencyReason
import com.devzakaria.disturbme.core.model.time.DmClock
import com.devzakaria.disturbme.engine.rules.DisturbLogger
import com.devzakaria.disturbme.engine.rules.OccurrenceKey
import java.time.Instant
import javax.inject.Inject
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

/** Emergency uses, snoozes and the disturb log: what the user did with each disturb. */
interface ActivityRepository : DisturbLogger {
    suspend fun logEmergency(event: EmergencyEvent)

    /** Drops disturb log rows older than [before], so the table doesn't grow forever. */
    suspend fun pruneLog(before: Instant)

    fun observeEmergencies(from: Instant, to: Instant): Flow<List<EmergencyEvent>>

    suspend fun logSnooze(ruleId: Long, occurrenceKey: String, minutes: Int)

    /** How many times this firing of the rule was snoozed (strictness limits it). */
    suspend fun snoozeCount(ruleId: Long, occurrenceKey: String): Int

    fun observeLog(from: Instant, to: Instant): Flow<List<DisturbLogEntry>>

    fun observeLogCount(): Flow<Int>
}

internal class RoomActivityRepository @Inject constructor(private val dao: ActivityDao, private val clock: DmClock) :
    ActivityRepository {
    override suspend fun log(entry: DisturbLogEntry) {
        // Previews ("Test this rule now") never reach the stats.
        if (OccurrenceKey.isPreview(entry.occurrenceKey)) return
        dao.insertLog(
            DisturbLogEntity(
                ruleId = entry.ruleId,
                at = entry.at,
                type = entry.type.name,
                outcome = entry.outcome.name,
                occurrenceKey = entry.occurrenceKey,
            ),
        )
    }

    override suspend fun logEmergency(event: EmergencyEvent) = dao.insertEmergency(
        EmergencyEventEntity(
            ruleId = event.ruleId,
            at = event.at,
            reason = event.reason.name,
            unlockMinutes = event.unlockMinutes,
        ),
    )

    override fun observeEmergencies(from: Instant, to: Instant): Flow<List<EmergencyEvent>> =
        dao.observeEmergencies(from, to).map { list ->
            list.map { EmergencyEvent(it.ruleId, it.at, EmergencyReason.valueOf(it.reason), it.unlockMinutes) }
        }

    override suspend fun logSnooze(ruleId: Long, occurrenceKey: String, minutes: Int) = dao.insertSnooze(
        SnoozeEventEntity(ruleId = ruleId, occurrenceKey = occurrenceKey, at = clock.now(), minutes = minutes),
    )

    override suspend fun snoozeCount(ruleId: Long, occurrenceKey: String): Int = dao.snoozeCount(ruleId, occurrenceKey)

    override fun observeLog(from: Instant, to: Instant): Flow<List<DisturbLogEntry>> =
        dao.observeLog(from, to).map { list ->
            list.map {
                DisturbLogEntry(
                    it.ruleId,
                    it.at,
                    DisturbType.valueOf(it.type),
                    DisturbOutcome.valueOf(it.outcome),
                    it.occurrenceKey,
                )
            }
        }

    override fun observeLogCount(): Flow<Int> = dao.observeLogCount()

    override suspend fun pruneLog(before: Instant) = dao.deleteLogBefore(before)
}
