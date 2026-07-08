package com.ramakoti.app.domain.usecase

import com.ramakoti.app.domain.model.ThemeMode
import com.ramakoti.app.domain.model.UserPreferences
import com.ramakoti.app.domain.repository.PreferencesRepository
import kotlinx.coroutines.flow.Flow
import javax.inject.Inject

class ObservePreferencesUseCase @Inject constructor(
    private val prefs: PreferencesRepository
) {
    operator fun invoke(): Flow<UserPreferences> = prefs.preferences
}

class SetThemeModeUseCase @Inject constructor(
    private val prefs: PreferencesRepository
) {
    suspend operator fun invoke(mode: ThemeMode) = prefs.setThemeMode(mode)
}

class SetDynamicColorUseCase @Inject constructor(
    private val prefs: PreferencesRepository
) {
    suspend operator fun invoke(enabled: Boolean) = prefs.setDynamicColor(enabled)
}

class SetSelectedChantUseCase @Inject constructor(
    private val prefs: PreferencesRepository
) {
    suspend operator fun invoke(chantId: String) = prefs.setSelectedChant(chantId)
}

class SetHapticsUseCase @Inject constructor(
    private val prefs: PreferencesRepository
) {
    suspend operator fun invoke(enabled: Boolean) = prefs.setHaptics(enabled)
}

class SetSoundUseCase @Inject constructor(
    private val prefs: PreferencesRepository
) {
    suspend operator fun invoke(enabled: Boolean) = prefs.setSound(enabled)
}

class SetReminderUseCase @Inject constructor(
    private val prefs: PreferencesRepository
) {
    suspend operator fun invoke(enabled: Boolean, hour: Int, minute: Int) {
        prefs.setReminderEnabled(enabled)
        prefs.setReminderTime(hour, minute)
    }
}

class SetLenientMatchingUseCase @Inject constructor(
    private val prefs: PreferencesRepository
) {
    suspend operator fun invoke(enabled: Boolean) = prefs.setLenientMatching(enabled)
}
