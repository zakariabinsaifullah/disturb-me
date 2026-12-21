package com.devzakaria.disturbme.core.data.repository

import com.devzakaria.disturbme.core.data.mapper.stepEntities
import com.devzakaria.disturbme.core.data.mapper.toEntity
import com.devzakaria.disturbme.core.data.mapper.toModel
import com.devzakaria.disturbme.core.database.dao.RuleDao
import com.devzakaria.disturbme.core.model.Rule
import com.devzakaria.disturbme.core.model.time.DmClock
import java.time.Instant
import javax.inject.Inject
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

interface RuleRepository {
    fun observeRules(): Flow<List<Rule>>

    fun observeRule(id: Long): Flow<Rule?>

    fun observeCount(): Flow<Int>

    suspend fun getRule(id: Long): Rule?

    suspend fun getEnabledRules(): List<Rule>

    /** Creates the rule (id 0) or replaces it. Returns its id. */
    suspend fun save(rule: Rule): Long

    suspend fun delete(id: Long)

    suspend fun setEnabled(id: Long, enabled: Boolean)

    /** Pauses one rule until [until]; null resumes it. */
    suspend fun pause(id: Long, until: Instant?)
}

internal class RoomRuleRepository @Inject constructor(private val dao: RuleDao, private val clock: DmClock) :
    RuleRepository {
    override fun observeRules(): Flow<List<Rule>> = dao.observeAll().map { list -> list.map { it.toModel() } }

    override fun observeRule(id: Long): Flow<Rule?> = dao.observe(id).map { it?.toModel() }

    override fun observeCount(): Flow<Int> = dao.observeCount()

    override suspend fun getRule(id: Long): Rule? = dao.get(id)?.toModel()

    override suspend fun getEnabledRules(): List<Rule> = dao.getEnabled().map { it.toModel() }

    override suspend fun save(rule: Rule): Long {
        val stamped = if (rule.id == Rule.NEW_ID) rule.copy(createdAt = clock.now()) else rule
        return dao.upsert(stamped.toEntity(), stamped.stepEntities())
    }

    override suspend fun delete(id: Long) = dao.delete(id)

    override suspend fun setEnabled(id: Long, enabled: Boolean) = dao.setEnabled(id, enabled)

    override suspend fun pause(id: Long, until: Instant?) = dao.setPausedUntil(id, until)
}
