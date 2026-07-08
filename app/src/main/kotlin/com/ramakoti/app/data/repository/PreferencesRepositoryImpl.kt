package com.ramakoti.app.data.repository

import com.ramakoti.app.data.preferences.PreferencesDataSource
import com.ramakoti.app.domain.model.ThemeMode
import com.ramakoti.app.domain.model.UserPreferences
import com.ramakoti.app.domain.repository.PreferencesRepository
import kotlinx.coroutines.flow.Flow
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class PreferencesRepositoryImpl @Inject constructor(
    private val source: PreferencesDataSource
) : PreferencesRepository {

    override val preferences: Flow<UserPreferences> = source.preferences

    override suspend fun setThemeMode(mode: ThemeMode) = source.setThemeMode(mode)
    override suspend fun setDynamicColor(enabled: Boolean) = source.setDynamicColor(enabled)
    override suspend fun setSelectedChant(chantId: String) = source.setSelectedChant(chantId)
    override suspend fun setHaptics(enabled: Boolean) = source.setHaptics(enabled)
    override suspend fun setSound(enabled: Boolean) = source.setSound(enabled)
    override suspend fun setReminderEnabled(enabled: Boolean) = source.setReminderEnabled(enabled)
    override suspend fun setReminderTime(hour: Int, minute: Int) = source.setReminderTime(hour, minute)
    override suspend fun setLanguage(language: String) = source.setLanguage(language)
    override suspend fun setLenientMatching(enabled: Boolean) = source.setLenientMatching(enabled)
    override suspend fun clear() = source.clear()
}
