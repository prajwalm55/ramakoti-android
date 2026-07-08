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
    val language: String,
    /**
     * When true, the recogniser counts a chant if at least [LENIENT_RATIO] of
     * the phrase's words fuzzy-match. Designed for elderly devotees whose
     * pronunciation may vary. When false, only exact word-boundary matches
     * count.
     */
    val lenientMatchingEnabled: Boolean
) {
    val fuzzyWordRatio: Double?
        get() = if (lenientMatchingEnabled) LENIENT_RATIO else null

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
            language = LANGUAGE_SYSTEM,
            lenientMatchingEnabled = true
        )

        const val LANGUAGE_SYSTEM = "system"
        const val LENIENT_RATIO = 0.5
    }
}

enum class ThemeMode { SYSTEM, LIGHT, DARK }
