package com.devzakaria.disturbme.core.data.repository

import com.devzakaria.disturbme.core.datastore.SettingsDataSource
import com.devzakaria.disturbme.core.model.UserSettings
import com.devzakaria.disturbme.engine.rules.PauseState
import java.time.Instant
import javax.inject.Inject
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

interface SettingsRepository {
    val settings: Flow<UserSettings>

    /** The pauses the rule engine needs, kept in step with settings. */
    val pauses: Flow<PauseState>

    suspend fun current(): UserSettings

    suspend fun update(transform: (UserSettings) -> UserSettings)

    /** "Pause all" until [until]; null resumes. Strictness checks happen in the caller (Phase 7). */
    suspend fun pauseAll(until: Instant?)

    /** Private prayer pause; null resumes. */
    suspend fun pausePrayers(until: Instant?)
}

internal class DataStoreSettingsRepository @Inject constructor(private val source: SettingsDataSource) :
    SettingsRepository {
    override val settings: Flow<UserSettings> = source.settings

    override val pauses: Flow<PauseState> = settings.map { PauseState(it.pauseAllUntil, it.prayerPauseUntil) }

    override suspend fun current(): UserSettings = settings.first()

    override suspend fun update(transform: (UserSettings) -> UserSettings) = source.update(transform)

    override suspend fun pauseAll(until: Instant?) = source.update { it.copy(pauseAllUntil = until) }

    override suspend fun pausePrayers(until: Instant?) = source.update { it.copy(prayerPauseUntil = until) }
}
