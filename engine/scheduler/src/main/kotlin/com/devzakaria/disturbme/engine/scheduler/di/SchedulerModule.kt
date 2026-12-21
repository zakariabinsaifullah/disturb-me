package com.devzakaria.disturbme.engine.scheduler.di

import com.devzakaria.disturbme.engine.rules.DisturbScheduler
import com.devzakaria.disturbme.engine.scheduler.ScheduleSync
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent

@Module
@InstallIn(SingletonComponent::class)
internal abstract class SchedulerModule {
    @Binds
    abstract fun bindsDisturbScheduler(impl: ScheduleSync): DisturbScheduler
}
