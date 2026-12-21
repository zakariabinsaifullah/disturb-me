package com.devzakaria.disturbme.engine.disturb.di

import com.devzakaria.disturbme.engine.disturb.NotificationDisturbPerformer
import com.devzakaria.disturbme.engine.rules.DisturbPerformer
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent

@Module
@InstallIn(SingletonComponent::class)
internal abstract class DisturbModule {
    @Binds
    abstract fun bindsDisturbPerformer(impl: NotificationDisturbPerformer): DisturbPerformer
}
