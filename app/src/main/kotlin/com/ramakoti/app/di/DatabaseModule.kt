package com.ramakoti.app.di

import android.content.Context
import androidx.room.Room
import com.ramakoti.app.data.database.RamakotiDatabase
import com.ramakoti.app.data.database.dao.CustomChantDao
import com.ramakoti.app.data.database.dao.GoalDao
import com.ramakoti.app.data.database.dao.SessionDao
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
    fun provideDatabase(@ApplicationContext context: Context): RamakotiDatabase =
        Room.databaseBuilder(
            context,
            RamakotiDatabase::class.java,
            RamakotiDatabase.DATABASE_NAME
        )
            .addMigrations(RamakotiDatabase.MIGRATION_1_2)
            .fallbackToDestructiveMigrationOnDowngrade()
            .build()

    @Provides
    fun provideSessionDao(db: RamakotiDatabase): SessionDao = db.sessionDao()

    @Provides
    fun provideGoalDao(db: RamakotiDatabase): GoalDao = db.goalDao()

    @Provides
    fun provideCustomChantDao(db: RamakotiDatabase): CustomChantDao = db.customChantDao()
}
