package com.devzakaria.disturbme.core.database.di

import android.content.Context
import androidx.room.Room
import com.devzakaria.disturbme.core.database.ALL_MIGRATIONS
import com.devzakaria.disturbme.core.database.DisturbMeDatabase
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object DatabaseModule {
    @Provides
    @Singleton
    fun providesDatabase(@ApplicationContext context: Context): DisturbMeDatabase =
        Room.databaseBuilder(context, DisturbMeDatabase::class.java, DisturbMeDatabase.NAME)
            .addMigrations(*ALL_MIGRATIONS)
            .build()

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
