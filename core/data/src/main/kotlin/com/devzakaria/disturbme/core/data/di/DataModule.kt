package com.devzakaria.disturbme.core.data.di

import com.devzakaria.disturbme.core.data.repository.ActivityRepository
import com.devzakaria.disturbme.core.data.repository.AssetCityRepository
import com.devzakaria.disturbme.core.data.repository.CityRepository
import com.devzakaria.disturbme.core.data.repository.DataStoreSettingsRepository
import com.devzakaria.disturbme.core.data.repository.DefaultStatsRepository
import com.devzakaria.disturbme.core.data.repository.PrayerLogRepository
import com.devzakaria.disturbme.core.data.repository.RoomActivityRepository
import com.devzakaria.disturbme.core.data.repository.RoomPrayerLogRepository
import com.devzakaria.disturbme.core.data.repository.RoomRuleRepository
import com.devzakaria.disturbme.core.data.repository.RoomScheduleRepository
import com.devzakaria.disturbme.core.data.repository.RoomUsageRepository
import com.devzakaria.disturbme.core.data.repository.RuleRepository
import com.devzakaria.disturbme.core.data.repository.ScheduleRepository
import com.devzakaria.disturbme.core.data.repository.SettingsRepository
import com.devzakaria.disturbme.core.data.repository.StatsRepository
import com.devzakaria.disturbme.core.data.repository.UsageRepository
import com.devzakaria.disturbme.engine.rules.DisturbLogger
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent

@Module
@InstallIn(SingletonComponent::class)
internal abstract class DataModule {
    @Binds
    abstract fun bindsRuleRepository(impl: RoomRuleRepository): RuleRepository

    @Binds
    abstract fun bindsPrayerLogRepository(impl: RoomPrayerLogRepository): PrayerLogRepository

    @Binds
    abstract fun bindsUsageRepository(impl: RoomUsageRepository): UsageRepository

    @Binds
    abstract fun bindsActivityRepository(impl: RoomActivityRepository): ActivityRepository

    @Binds
    abstract fun bindsDisturbLogger(impl: RoomActivityRepository): DisturbLogger

    @Binds
    abstract fun bindsSettingsRepository(impl: DataStoreSettingsRepository): SettingsRepository

    @Binds
    abstract fun bindsCityRepository(impl: AssetCityRepository): CityRepository

    @Binds
    abstract fun bindsScheduleRepository(impl: RoomScheduleRepository): ScheduleRepository

    @Binds
    abstract fun bindsStatsRepository(impl: DefaultStatsRepository): StatsRepository
}
