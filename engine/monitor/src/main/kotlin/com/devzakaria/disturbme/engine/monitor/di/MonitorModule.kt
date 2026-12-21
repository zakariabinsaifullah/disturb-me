package com.devzakaria.disturbme.engine.monitor.di

import com.devzakaria.disturbme.core.common.apps.ForegroundApps
import com.devzakaria.disturbme.engine.monitor.UsageEventsDetector
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent

@Module
@InstallIn(SingletonComponent::class)
internal abstract class MonitorModule {
    @Binds
    abstract fun bindsForegroundApps(impl: UsageEventsDetector): ForegroundApps
}
