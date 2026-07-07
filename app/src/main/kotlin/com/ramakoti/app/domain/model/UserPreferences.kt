package com.ramakoti.app.domain.model

/**
 * Snapshot of all user preferences.
 *
 * Emitted as an immutable value from [com.ramakoti.app.domain.repository.PreferencesRepository].
 */
data class UserPreferences(
    val themeMode: ThemeMode,
    val useDynamicColor: Boolean,
    val selectedChantId: String,
    val hapticsEnabled: Boolean,
    val soundEnabled: Boolean,
    val reminderEnabled: Boolean,
    val reminderHour: Int,
    val reminderMinute: Int,
    val language: String
) {
    companion object {
        val DEFAULT = UserPreferences(
            themeMode = ThemeMode.SYSTEM,
            useDynamicColor = false,
            selectedChantId = Chants.ID_SRI_RAMA,
            hapticsEnabled = true,
            soundEnabled = false,
            reminderEnabled = false,
            reminderHour = 7,
            reminderMinute = 0,
            language = LANGUAGE_SYSTEM
        )

        const val LANGUAGE_SYSTEM = "system"
    }
}

enum class ThemeMode { SYSTEM, LIGHT, DARK }
