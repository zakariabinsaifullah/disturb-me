package com.devzakaria.disturbme.core.database.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Update
import com.devzakaria.disturbme.core.database.entity.DisturbStepEntity
import com.devzakaria.disturbme.core.database.entity.RuleEntity
import com.devzakaria.disturbme.core.database.entity.RuleWithSteps
import java.time.Instant
import kotlinx.coroutines.flow.Flow

@Dao
abstract class RuleDao {
    @Transaction
    @Query("SELECT * FROM rules ORDER BY triggerKind, createdAt")
    abstract fun observeAll(): Flow<List<RuleWithSteps>>

    @Transaction
    @Query("SELECT * FROM rules WHERE id = :id")
    abstract fun observe(id: Long): Flow<RuleWithSteps?>

    @Transaction
    @Query("SELECT * FROM rules WHERE id = :id")
    abstract suspend fun get(id: Long): RuleWithSteps?

    @Transaction
    @Query("SELECT * FROM rules WHERE enabled = 1")
    abstract suspend fun getEnabled(): List<RuleWithSteps>

    @Query("SELECT COUNT(*) FROM rules")
    abstract fun observeCount(): Flow<Int>

    @Query("UPDATE rules SET enabled = :enabled WHERE id = :id")
    abstract suspend fun setEnabled(id: Long, enabled: Boolean)

    @Query("UPDATE rules SET pausedUntil = :until WHERE id = :id")
    abstract suspend fun setPausedUntil(id: Long, until: Instant?)

    @Query("DELETE FROM rules WHERE id = :id")
    abstract suspend fun delete(id: Long)

    /** Inserts a new rule (id 0) or replaces an existing one together with all its steps. Returns the id. */
    @Transaction
    open suspend fun upsert(rule: RuleEntity, steps: List<DisturbStepEntity>): Long {
        val id = if (rule.id == 0L) {
            insertRule(rule)
        } else {
            updateRule(rule)
            deleteSteps(rule.id)
            rule.id
        }
        insertSteps(steps.mapIndexed { index, step -> step.copy(id = 0, ruleId = id, position = index) })
        return id
    }

    @Insert
    protected abstract suspend fun insertRule(rule: RuleEntity): Long

    @Update
    protected abstract suspend fun updateRule(rule: RuleEntity)

    @Insert
    protected abstract suspend fun insertSteps(steps: List<DisturbStepEntity>)

    @Query("DELETE FROM disturb_steps WHERE ruleId = :ruleId")
    protected abstract suspend fun deleteSteps(ruleId: Long)
}
