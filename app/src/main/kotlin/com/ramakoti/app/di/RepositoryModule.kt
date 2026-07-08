package com.ramakoti.app.di

import com.ramakoti.app.data.repository.CustomChantRepositoryImpl
import com.ramakoti.app.data.repository.GoalRepositoryImpl
import com.ramakoti.app.data.repository.PreferencesRepositoryImpl
import com.ramakoti.app.data.repository.SessionRepositoryImpl
import com.ramakoti.app.domain.repository.CustomChantRepository
import com.ramakoti.app.domain.repository.GoalRepository
import com.ramakoti.app.domain.repository.PreferencesRepository
import com.ramakoti.app.domain.repository.SessionRepository
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
abstract class RepositoryModule {

    @Binds
    @Singleton
    abstract fun bindSessionRepository(impl: SessionRepositoryImpl): SessionRepository

    @Binds
    @Singleton
    abstract fun bindGoalRepository(impl: GoalRepositoryImpl): GoalRepository

    @Binds
    @Singleton
    abstract fun bindPreferencesRepository(impl: PreferencesRepositoryImpl): PreferencesRepository

    @Binds
    @Singleton
    abstract fun bindCustomChantRepository(impl: CustomChantRepositoryImpl): CustomChantRepository
}
