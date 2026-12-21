package com.devzakaria.disturbme.core.data.repository

import com.devzakaria.disturbme.core.database.dao.PrayerCheckInDao
import com.devzakaria.disturbme.core.database.entity.PrayerCheckInEntity
import com.devzakaria.disturbme.core.model.PrayerCheckIn
import com.devzakaria.disturbme.core.model.PrayerStatus
import com.devzakaria.disturbme.core.model.Waqt
import com.devzakaria.disturbme.core.model.time.DmClock
import java.time.LocalDate
import javax.inject.Inject
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

/** The private prayer log built from "Did you pray?" check-ins. */
interface PrayerLogRepository {
    /** Check-ins from [from] to [to], both inclusive. */
    fun observeCheckIns(from: LocalDate, to: LocalDate): Flow<List<PrayerCheckIn>>

    /** Records (or changes) the answer for one prayer. Only ON_TIME, LATE and MISSED are stored. */
    suspend fun checkIn(date: LocalDate, waqt: Waqt, status: PrayerStatus)

    suspend fun clear(date: LocalDate, waqt: Waqt)
}

internal class RoomPrayerLogRepository @Inject constructor(
    private val dao: PrayerCheckInDao,
    private val clock: DmClock,
) : PrayerLogRepository {
    override fun observeCheckIns(from: LocalDate, to: LocalDate): Flow<List<PrayerCheckIn>> =
        dao.observeBetween(from, to).map { list ->
            list.map { PrayerCheckIn(it.date, Waqt.valueOf(it.waqt), PrayerStatus.valueOf(it.status), it.recordedAt) }
        }

    override suspend fun checkIn(date: LocalDate, waqt: Waqt, status: PrayerStatus) {
        require(status in STORED) { "Only answers are stored, not $status" }
        dao.upsert(PrayerCheckInEntity(date, waqt.name, status.name, clock.now()))
    }

    override suspend fun clear(date: LocalDate, waqt: Waqt) = dao.delete(date, waqt.name)

    private companion object {
        val STORED = setOf(PrayerStatus.ON_TIME, PrayerStatus.LATE, PrayerStatus.MISSED)
    }
}
