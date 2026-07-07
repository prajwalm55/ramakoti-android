package com.ramakoti.app.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.ramakoti.app.domain.model.ThemeMode
import com.ramakoti.app.domain.usecase.ObservePreferencesUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

/**
 * Top-level view model that exposes just enough state for [com.ramakoti.app.MainActivity]
 * to configure theming and hide the splash screen.
 */
@HiltViewModel
class MainViewModel @Inject constructor(
    private val observePreferences: ObservePreferencesUseCase
) : ViewModel() {

    data class State(
        val isLoading: Boolean = true,
        val themeMode: ThemeMode = ThemeMode.SYSTEM,
        val useDynamicColor: Boolean = false
    )

    private val _state = MutableStateFlow(State())
    val state: StateFlow<State> = _state.asStateFlow()

    init {
        viewModelScope.launch {
            observePreferences().collect { prefs ->
                _state.value = State(
                    isLoading = false,
                    themeMode = prefs.themeMode,
                    useDynamicColor = prefs.useDynamicColor
                )
            }
        }
    }
}
