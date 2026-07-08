package com.ramakoti.app.domain.repository

import com.ramakoti.app.domain.model.ThemeMode
import com.ramakoti.app.domain.model.UserPreferences
import kotlinx.coroutines.flow.Flow

interface PreferencesRepository {

    val preferences: Flow<UserPreferences>

    suspend fun setThemeMode(mode: ThemeMode)
    suspend fun setDynamicColor(enabled: Boolean)
    suspend fun setSelectedChant(chantId: String)
    suspend fun setHaptics(enabled: Boolean)
    suspend fun setSound(enabled: Boolean)
    suspend fun setReminderEnabled(enabled: Boolean)
    suspend fun setReminderTime(hour: Int, minute: Int)
    suspend fun setLanguage(language: String)
    suspend fun setLenientMatching(enabled: Boolean)
    suspend fun clear()
}
