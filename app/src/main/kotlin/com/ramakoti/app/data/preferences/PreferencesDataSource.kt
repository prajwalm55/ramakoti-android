package com.ramakoti.app.data.preferences

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.ramakoti.app.domain.model.Chants
import com.ramakoti.app.domain.model.ThemeMode
import com.ramakoti.app.domain.model.UserPreferences
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import javax.inject.Singleton

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(
    name = "ramakoti_prefs"
)

/**
 * DataStore-backed source of truth for user preferences.
 *
 * Exposes a single [Flow] of [UserPreferences] to consumers so screens can
 * observe changes reactively without ever seeing raw DataStore keys.
 */
@Singleton
class PreferencesDataSource @Inject constructor(
    @ApplicationContext private val context: Context
) {

    private object Keys {
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val DYNAMIC_COLOR = booleanPreferencesKey("dynamic_color")
        val SELECTED_CHANT = stringPreferencesKey("selected_chant")
        val HAPTICS = booleanPreferencesKey("haptics")
        val SOUND = booleanPreferencesKey("sound")
        val REMINDER_ENABLED = booleanPreferencesKey("reminder_enabled")
        val REMINDER_HOUR = intPreferencesKey("reminder_hour")
        val REMINDER_MINUTE = intPreferencesKey("reminder_minute")
        val LANGUAGE = stringPreferencesKey("language")
        val LENIENT_MATCHING = booleanPreferencesKey("lenient_matching")
    }

    val preferences: Flow<UserPreferences> = context.dataStore.data.map { p ->
        UserPreferences(
            themeMode = p[Keys.THEME_MODE]?.let { runCatching { ThemeMode.valueOf(it) }.getOrNull() }
                ?: ThemeMode.SYSTEM,
            useDynamicColor = p[Keys.DYNAMIC_COLOR] ?: false,
            selectedChantId = p[Keys.SELECTED_CHANT] ?: Chants.ID_SRI_RAMA,
            hapticsEnabled = p[Keys.HAPTICS] ?: true,
            soundEnabled = p[Keys.SOUND] ?: false,
            reminderEnabled = p[Keys.REMINDER_ENABLED] ?: false,
            reminderHour = p[Keys.REMINDER_HOUR] ?: 7,
            reminderMinute = p[Keys.REMINDER_MINUTE] ?: 0,
            language = p[Keys.LANGUAGE] ?: UserPreferences.LANGUAGE_SYSTEM,
            lenientMatchingEnabled = p[Keys.LENIENT_MATCHING] ?: true
        )
    }

    suspend fun setThemeMode(mode: ThemeMode) {
        context.dataStore.edit { it[Keys.THEME_MODE] = mode.name }
    }

    suspend fun setDynamicColor(enabled: Boolean) {
        context.dataStore.edit { it[Keys.DYNAMIC_COLOR] = enabled }
    }

    suspend fun setSelectedChant(chantId: String) {
        context.dataStore.edit { it[Keys.SELECTED_CHANT] = chantId }
    }

    suspend fun setHaptics(enabled: Boolean) {
        context.dataStore.edit { it[Keys.HAPTICS] = enabled }
    }

    suspend fun setSound(enabled: Boolean) {
        context.dataStore.edit { it[Keys.SOUND] = enabled }
    }

    suspend fun setReminderEnabled(enabled: Boolean) {
        context.dataStore.edit { it[Keys.REMINDER_ENABLED] = enabled }
    }

    suspend fun setReminderTime(hour: Int, minute: Int) {
        context.dataStore.edit {
            it[Keys.REMINDER_HOUR] = hour.coerceIn(0, 23)
            it[Keys.REMINDER_MINUTE] = minute.coerceIn(0, 59)
        }
    }

    suspend fun setLanguage(language: String) {
        context.dataStore.edit { it[Keys.LANGUAGE] = language }
    }

    suspend fun setLenientMatching(enabled: Boolean) {
        context.dataStore.edit { it[Keys.LENIENT_MATCHING] = enabled }
    }

    suspend fun clear() {
        context.dataStore.edit { it.clear() }
    }
}
