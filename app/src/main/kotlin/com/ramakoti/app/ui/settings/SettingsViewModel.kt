package com.ramakoti.app.ui.settings

import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.ramakoti.app.core.reminder.ReminderScheduler
import com.ramakoti.app.data.backup.BackupManager
import com.ramakoti.app.domain.model.ThemeMode
import com.ramakoti.app.domain.model.UserPreferences
import com.ramakoti.app.domain.usecase.ObservePreferencesUseCase
import com.ramakoti.app.domain.usecase.SetDynamicColorUseCase
import com.ramakoti.app.domain.usecase.SetHapticsUseCase
import com.ramakoti.app.domain.usecase.SetLenientMatchingUseCase
import com.ramakoti.app.domain.usecase.SetReminderUseCase
import com.ramakoti.app.domain.usecase.SetSoundUseCase
import com.ramakoti.app.domain.usecase.SetThemeModeUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class SettingsViewModel @Inject constructor(
    observePreferences: ObservePreferencesUseCase,
    private val setThemeMode: SetThemeModeUseCase,
    private val setDynamicColor: SetDynamicColorUseCase,
    private val setHaptics: SetHapticsUseCase,
    private val setSound: SetSoundUseCase,
    private val setReminder: SetReminderUseCase,
    private val setLenientMatching: SetLenientMatchingUseCase,
    private val reminderScheduler: ReminderScheduler,
    private val backupManager: BackupManager
) : ViewModel() {

    data class State(
        val preferences: UserPreferences = UserPreferences.DEFAULT,
        val themePickerVisible: Boolean = false,
        val timePickerVisible: Boolean = false,
        val message: String? = null
    )

    private val themePickerVisible = MutableStateFlow(false)
    private val timePickerVisible = MutableStateFlow(false)
    private val message = MutableStateFlow<String?>(null)

    val state: StateFlow<State> = combine(
        observePreferences(),
        themePickerVisible,
        timePickerVisible,
        message
    ) { prefs, theme, time, msg ->
        State(
            preferences = prefs,
            themePickerVisible = theme,
            timePickerVisible = time,
            message = msg
        )
    }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = State()
        )

    fun onThemePickerRequested() { themePickerVisible.value = true }
    fun onThemePickerDismissed() { themePickerVisible.value = false }
    fun onThemeSelected(mode: ThemeMode) {
        viewModelScope.launch {
            setThemeMode(mode)
            themePickerVisible.value = false
        }
    }

    fun onDynamicColorToggled(enabled: Boolean) {
        viewModelScope.launch { setDynamicColor(enabled) }
    }

    fun onHapticsToggled(enabled: Boolean) {
        viewModelScope.launch { setHaptics(enabled) }
    }

    fun onSoundToggled(enabled: Boolean) {
        viewModelScope.launch { setSound(enabled) }
    }

    fun onLenientMatchingToggled(enabled: Boolean) {
        viewModelScope.launch { setLenientMatching(enabled) }
    }

    fun onReminderToggled(enabled: Boolean) {
        val current = state.value.preferences
        viewModelScope.launch {
            setReminder(enabled = enabled, hour = current.reminderHour, minute = current.reminderMinute)
            if (enabled) reminderScheduler.schedule(current.reminderHour, current.reminderMinute)
            else reminderScheduler.cancel()
        }
    }

    fun onReminderTimeRequested() { timePickerVisible.value = true }
    fun onReminderTimeDismissed() { timePickerVisible.value = false }
    fun onReminderTimeChosen(hour: Int, minute: Int) {
        val prefs = state.value.preferences
        viewModelScope.launch {
            setReminder(enabled = prefs.reminderEnabled, hour = hour, minute = minute)
            if (prefs.reminderEnabled) reminderScheduler.schedule(hour, minute)
            timePickerVisible.value = false
        }
    }

    fun exportBackup(uri: Uri, successTemplate: (Int) -> String, failureMessage: String) {
        viewModelScope.launch {
            runCatching { backupManager.exportTo(uri) }
                .onSuccess { summary -> message.value = successTemplate(summary.sessions) }
                .onFailure { message.value = failureMessage }
        }
    }

    fun importBackup(uri: Uri, successTemplate: (Int) -> String, failureMessage: String) {
        viewModelScope.launch {
            runCatching { backupManager.importFrom(uri) }
                .onSuccess { summary ->
                    message.value = successTemplate(summary.sessions)
                    reminderScheduler.reconcileFromPreferences()
                }
                .onFailure { message.value = failureMessage }
        }
    }

    fun consumeMessage() { message.value = null }
}
