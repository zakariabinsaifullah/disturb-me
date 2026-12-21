package com.devzakaria.disturbme.core.data.repository

import com.devzakaria.disturbme.core.database.dao.UsageDao
import com.devzakaria.disturbme.core.database.entity.DailyUsageEntity
import com.devzakaria.disturbme.core.database.entity.UsageSessionEntity
import com.devzakaria.disturbme.core.model.DailyUsage
import com.devzakaria.disturbme.core.model.UsageSession
import com.devzakaria.disturbme.core.model.time.DmClock
import java.time.Instant
import java.time.LocalDate
import javax.inject.Inject
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

/** App usage measured by the monitor (Phase 6). All of it stays on the phone. */
interface UsageRepository {
    /** Stores a finished session and adds it to that day's total (split at midnight if needed). */
    suspend fun recordSession(session: UsageSession)

    fun observeDailyUsage(from: LocalDate, to: LocalDate): Flow<List<DailyUsage>>

    suspend fun sessionsBetween(from: Instant, to: Instant): List<UsageSession>

    /** Drops raw sessions older than [before]; daily totals are kept. */
    suspend fun pruneSessions(before: Instant)
}

internal class RoomUsageRepository @Inject constructor(private val dao: UsageDao, private val clock: DmClock) :
    UsageRepository {
    override suspend fun recordSession(session: UsageSession) {
        require(!session.end.isBefore(session.start)) { "Session ends before it starts" }
        dao.insertSession(
            UsageSessionEntity(packageName = session.packageName, start = session.start, end = session.end),
        )
        val zone = clock.zone()
        var cursor = session.start
        var firstPart = true
        while (cursor.isBefore(session.end)) {
            val date = cursor.atZone(zone).toLocalDate()
            val nextMidnight = date.plusDays(1).atStartOfDay(zone).toInstant()
            val partEnd = minOf(nextMidnight, session.end)
            val existing = dao.daily(date, session.packageName)
            dao.upsertDaily(
                DailyUsageEntity(
                    date = date,
                    packageName = session.packageName,
                    usedMillis = (existing?.usedMillis ?: 0) + (partEnd.toEpochMilli() - cursor.toEpochMilli()),
                    // An open is counted once, on the day the session started.
                    opens = (existing?.opens ?: 0) + if (firstPart) 1 else 0,
                ),
            )
            firstPart = false
            cursor = partEnd
        }
    }

    override fun observeDailyUsage(from: LocalDate, to: LocalDate): Flow<List<DailyUsage>> =
        dao.observeDailyBetween(from, to).map { list ->
            list.map { DailyUsage(it.date, it.packageName, it.usedMillis, it.opens) }
        }

    override suspend fun sessionsBetween(from: Instant, to: Instant): List<UsageSession> =
        dao.sessionsBetween(from, to).map { UsageSession(it.packageName, it.start, it.end) }

    override suspend fun pruneSessions(before: Instant) = dao.deleteSessionsBefore(before)
}
