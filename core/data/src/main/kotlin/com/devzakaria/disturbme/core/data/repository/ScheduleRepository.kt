package com.devzakaria.disturbme.core.data.repository

import com.devzakaria.disturbme.core.database.dao.ScheduleDao
import com.devzakaria.disturbme.core.database.entity.ScheduledDisturbEntity
import com.devzakaria.disturbme.core.model.DisturbType
import com.devzakaria.disturbme.engine.rules.PlannedDisturb
import java.time.Instant
import javax.inject.Inject
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

/** An alarm the app has set: the disturb it will show, its PendingIntent code, and whether it is exact. */
data class ScheduledAlarm(val requestCode: Int, val disturb: PlannedDisturb, val exact: Boolean)

/** The record of every alarm set with AlarmManager (engine:scheduler keeps it in step with reality). */
interface ScheduleRepository {
    suspend fun all(): List<ScheduledAlarm>

    fun observeAll(): Flow<List<ScheduledAlarm>>

    /** The next alarm after [after], for "Next disturb" on Home. */
    fun observeNext(after: Instant): Flow<ScheduledAlarm?>

    suspend fun escalations(ruleId: Long, occurrenceKey: String): List<ScheduledAlarm>

    suspend fun save(alarms: List<ScheduledAlarm>)

    suspend fun remove(requestCodes: List<Int>)
}

internal class RoomScheduleRepository @Inject constructor(private val dao: ScheduleDao) : ScheduleRepository {
    override suspend fun all() = dao.getAll().map { it.toModel() }

    override fun observeAll() = dao.observeAll().map { list -> list.map { it.toModel() } }

    override fun observeNext(after: Instant) = dao.observeNext(after).map { it?.toModel() }

    override suspend fun escalations(ruleId: Long, occurrenceKey: String) =
        dao.escalations(ruleId, occurrenceKey).map { it.toModel() }

    override suspend fun save(alarms: List<ScheduledAlarm>) = dao.upsert(
        alarms.map {
            ScheduledDisturbEntity(
                requestCode = it.requestCode,
                ruleId = it.disturb.ruleId,
                type = it.disturb.type.name,
                at = it.disturb.at,
                occurrenceKey = it.disturb.occurrenceKey,
                escalationLevel = it.disturb.escalationLevel,
                triggerAt = it.disturb.triggerAt,
                exact = it.exact,
            )
        },
    )

    override suspend fun remove(requestCodes: List<Int>) {
        if (requestCodes.isNotEmpty()) dao.delete(requestCodes)
    }

    private fun ScheduledDisturbEntity.toModel() = ScheduledAlarm(
        requestCode = requestCode,
        disturb = PlannedDisturb(ruleId, DisturbType.valueOf(type), at, occurrenceKey, escalationLevel, triggerAt),
        exact = exact,
    )
}
