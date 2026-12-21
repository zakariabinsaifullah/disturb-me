package com.devzakaria.disturbme.core.database.dao

import androidx.room.Dao
import androidx.room.Query
import androidx.room.Upsert
import com.devzakaria.disturbme.core.database.entity.ScheduledDisturbEntity
import java.time.Instant
import kotlinx.coroutines.flow.Flow

@Dao
interface ScheduleDao {
    @Query("SELECT * FROM scheduled_disturbs ORDER BY at")
    suspend fun getAll(): List<ScheduledDisturbEntity>

    @Query("SELECT * FROM scheduled_disturbs ORDER BY at")
    fun observeAll(): Flow<List<ScheduledDisturbEntity>>

    @Query("SELECT * FROM scheduled_disturbs WHERE at > :after ORDER BY at LIMIT 1")
    fun observeNext(after: Instant): Flow<ScheduledDisturbEntity?>

    @Query(
        "SELECT * FROM scheduled_disturbs " +
            "WHERE ruleId = :ruleId AND occurrenceKey = :occurrenceKey AND escalationLevel > 0",
    )
    suspend fun escalations(ruleId: Long, occurrenceKey: String): List<ScheduledDisturbEntity>

    @Upsert
    suspend fun upsert(items: List<ScheduledDisturbEntity>)

    @Query("DELETE FROM scheduled_disturbs WHERE requestCode IN (:codes)")
    suspend fun delete(codes: List<Int>)
}
