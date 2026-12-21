package com.devzakaria.disturbme.core.common

import android.os.SystemClock
import com.devzakaria.disturbme.core.model.time.DmClock
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import java.time.Instant
import java.time.ZoneId
import javax.inject.Inject
import javax.inject.Singleton

/** The real clock. The zone is read every time, so a time-zone change takes effect at once. */
@Singleton
class SystemDmClock @Inject constructor() : DmClock {
    override fun now(): Instant = Instant.now()

    override fun zone(): ZoneId = ZoneId.systemDefault()

    override fun elapsedRealtimeMillis(): Long = SystemClock.elapsedRealtime()
}

@Module
@InstallIn(SingletonComponent::class)
abstract class ClockModule {
    @Binds
    abstract fun bindsClock(clock: SystemDmClock): DmClock
}
