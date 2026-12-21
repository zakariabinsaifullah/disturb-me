package com.devzakaria.disturbme.di

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.core.Preferences
import androidx.room.Room
import com.devzakaria.disturbme.core.common.ClockModule
import com.devzakaria.disturbme.core.database.DisturbMeDatabase
import com.devzakaria.disturbme.core.database.di.DatabaseModule
import com.devzakaria.disturbme.core.datastore.di.DataStoreModule
import com.devzakaria.disturbme.core.model.time.DmClock
import com.devzakaria.disturbme.core.testing.FakeClock
import dagger.Module
import dagger.Provides
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import dagger.hilt.testing.TestInstallIn
import java.io.File
import java.util.UUID
import javax.inject.Singleton
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob

/** A fixed clock (Sunday 20 Dec 2026, 16:00 in Dhaka) so dates and screenshots never drift. */
@Module
@TestInstallIn(components = [SingletonComponent::class], replaces = [ClockModule::class])
object TestClockModule {
    @Provides
    @Singleton
    fun providesClock(): DmClock = FakeClock()
}

/** Every test gets an empty in-memory database. */
@Module
@TestInstallIn(components = [SingletonComponent::class], replaces = [DatabaseModule::class])
object TestDatabaseModule {
    @Provides
    @Singleton
    fun providesDatabase(@ApplicationContext context: Context): DisturbMeDatabase =
        Room.inMemoryDatabaseBuilder(context, DisturbMeDatabase::class.java).allowMainThreadQueries().build()

    @Provides
    fun providesRuleDao(db: DisturbMeDatabase) = db.ruleDao()

    @Provides
    fun providesPrayerCheckInDao(db: DisturbMeDatabase) = db.prayerCheckInDao()

    @Provides
    fun providesUsageDao(db: DisturbMeDatabase) = db.usageDao()

    @Provides
    fun providesActivityDao(db: DisturbMeDatabase) = db.activityDao()

    @Provides
    fun providesScheduleDao(db: DisturbMeDatabase) = db.scheduleDao()
}

/** Every test gets its own settings file (two DataStores on one file in one process is an error). */
@Module
@TestInstallIn(components = [SingletonComponent::class], replaces = [DataStoreModule::class])
object TestDataStoreModule {
    @Provides
    @Singleton
    fun providesSettingsDataStore(@ApplicationContext context: Context): DataStore<Preferences> =
        PreferenceDataStoreFactory.create(scope = CoroutineScope(Dispatchers.IO + SupervisorJob())) {
            File(context.cacheDir, "test-${UUID.randomUUID()}.preferences_pb")
        }
}
