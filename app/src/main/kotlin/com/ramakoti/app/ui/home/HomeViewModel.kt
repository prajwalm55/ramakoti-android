package com.ramakoti.app.ui.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.ramakoti.app.core.util.DateProvider
import com.ramakoti.app.data.speech.SpeechEvent
import com.ramakoti.app.data.speech.SpeechRecognitionManager
import com.ramakoti.app.domain.model.Chant
import com.ramakoti.app.domain.model.Chants
import com.ramakoti.app.domain.usecase.AddCustomChantUseCase
import com.ramakoti.app.domain.usecase.DeleteCustomChantUseCase
import com.ramakoti.app.domain.usecase.ObserveAllChantsUseCase
import com.ramakoti.app.domain.usecase.ObservePreferencesUseCase
import com.ramakoti.app.domain.usecase.ObserveTodayCountUseCase
import com.ramakoti.app.domain.usecase.ObserveTotalCountUseCase
import com.ramakoti.app.domain.usecase.SaveSessionUseCase
import com.ramakoti.app.domain.usecase.SetSelectedChantUseCase
import com.ramakoti.app.domain.usecase.UpdateCustomChantUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.launch
import javax.inject.Inject

/**
 * Coordinates the live counting screen.
 *
 * Observes the merged built-in + user-defined chant catalog and the user's
 * preferences, keeps the currently selected chant resolved to a rich [Chant]
 * value, and wires the fuzzy-matching preference through to
 * [SpeechRecognitionManager].
 */
@HiltViewModel
class HomeViewModel @Inject constructor(
    private val speechManager: SpeechRecognitionManager,
    private val observePreferences: ObservePreferencesUseCase,
    private val observeAllChants: ObserveAllChantsUseCase,
    private val observeTodayCount: ObserveTodayCountUseCase,
    private val observeTotalCount: ObserveTotalCountUseCase,
    private val saveSession: SaveSessionUseCase,
    private val setSelectedChant: SetSelectedChantUseCase,
    private val addCustomChant: AddCustomChantUseCase,
    private val updateCustomChant: UpdateCustomChantUseCase,
    private val deleteCustomChant: DeleteCustomChantUseCase,
    private val dateProvider: DateProvider
) : ViewModel() {

    private val _state = MutableStateFlow(HomeUiState())
    val state: StateFlow<HomeUiState> = _state.asStateFlow()

    private var sessionStartMs: Long = 0L
    private var saveInFlight: Boolean = false

    init {
        // Combine the full catalog with the user's preferences so the
        // currently-selected chant is always resolved against the latest
        // known chant list (built-in + custom).
        combine(observePreferences(), observeAllChants()) { prefs, chants ->
            val selected = chants.firstOrNull { it.id == prefs.selectedChantId } ?: Chants.DEFAULT
            Triple(prefs, chants, selected)
        }
            .onEach { (prefs, chants, selected) ->
                speechManager.setFuzzyWordRatio(prefs.fuzzyWordRatio)
                _state.value = _state.value.copy(
                    availableChants = chants,
                    selectedChant = selected,
                    hapticsEnabled = prefs.hapticsEnabled,
                    lenientMatching = prefs.lenientMatchingEnabled
                )
            }
            .launchIn(viewModelScope)

        observeTodayCount()
            .onEach { count -> _state.value = _state.value.copy(todayCount = count) }
            .launchIn(viewModelScope)

        observeTotalCount()
            .onEach { count -> _state.value = _state.value.copy(totalCount = count) }
            .launchIn(viewModelScope)

        _state.value = _state.value.copy(speechAvailable = speechManager.isRecognitionAvailable())

        speechManager.events
            .onEach(::handleSpeechEvent)
            .launchIn(viewModelScope)
    }

    /** Called from the screen after the microphone permission is granted. */
    fun onStartClick() {
        val current = _state.value
        if (current.status == SessionStatus.RUNNING) return
        if (!speechManager.isRecognitionAvailable()) {
            _state.value = current.copy(status = SessionStatus.ERROR, speechAvailable = false)
            return
        }
        if (current.status == SessionStatus.IDLE) {
            sessionStartMs = dateProvider.nowMs()
            _state.value = current.copy(
                sessionCount = 0,
                partialHypothesis = "",
                status = SessionStatus.RUNNING,
                listening = true
            )
        } else {
            _state.value = current.copy(status = SessionStatus.RUNNING, listening = true)
        }
        speechManager.start(current.selectedChant)
    }

    fun onPauseClick() {
        if (_state.value.status != SessionStatus.RUNNING) return
        speechManager.pause()
        _state.value = _state.value.copy(status = SessionStatus.PAUSED, listening = false)
    }

    fun onResumeClick() {
        if (_state.value.status != SessionStatus.PAUSED) return
        speechManager.resume()
        _state.value = _state.value.copy(status = SessionStatus.RUNNING, listening = true)
    }

    fun onStopClick() {
        if (_state.value.status == SessionStatus.IDLE) return
        val endMs = dateProvider.nowMs()
        val finalCount = speechManager.stop()
        val current = _state.value
        if (finalCount > 0 && !saveInFlight) {
            saveInFlight = true
            viewModelScope.launch {
                try {
                    saveSession(
                        chantId = current.selectedChant.id,
                        startTimeMs = sessionStartMs,
                        endTimeMs = endMs,
                        count = finalCount
                    )
                    val duration = com.ramakoti.app.core.util.DurationFormatter.format(endMs - sessionStartMs)
                    _state.value = _state.value.copy(
                        status = SessionStatus.IDLE,
                        listening = false,
                        sessionCount = 0,
                        partialHypothesis = "",
                        transientMessage = "Session saved · $finalCount chants in $duration"
                    )
                } finally {
                    saveInFlight = false
                }
            }
        } else {
            _state.value = current.copy(
                status = SessionStatus.IDLE,
                listening = false,
                sessionCount = 0,
                partialHypothesis = ""
            )
        }
    }

    fun onResetRequested() {
        _state.value = _state.value.copy(resetDialogVisible = true)
    }

    fun onResetConfirmed() {
        speechManager.resetSessionCount()
        _state.value = _state.value.copy(sessionCount = 0, resetDialogVisible = false, partialHypothesis = "")
    }

    fun onResetDismissed() {
        _state.value = _state.value.copy(resetDialogVisible = false)
    }

    fun onChangeChantRequested() {
        _state.value = _state.value.copy(chantPickerVisible = true)
    }

    fun onChantPickerDismissed() {
        _state.value = _state.value.copy(chantPickerVisible = false)
    }

    fun onChantSelected(chant: Chant) {
        _state.value = _state.value.copy(selectedChant = chant, chantPickerVisible = false)
        viewModelScope.launch { setSelectedChant(chant.id) }
        if (_state.value.status == SessionStatus.RUNNING) {
            speechManager.start(chant)
        }
    }

    // ---- Custom chant management --------------------------------------

    fun onAddCustomChantRequested() {
        _state.value = _state.value.copy(chantEditor = ChantEditorState(editing = null))
    }

    fun onEditCustomChantRequested(chant: Chant) {
        if (!chant.isCustom) return
        _state.value = _state.value.copy(chantEditor = ChantEditorState(editing = chant))
    }

    fun onCustomChantEditorDismissed() {
        _state.value = _state.value.copy(chantEditor = null)
    }

    fun onCustomChantSaved(displayName: String, primaryPhrase: String, aliases: List<String>) {
        val editing = _state.value.chantEditor?.editing
        viewModelScope.launch {
            if (editing == null) {
                addCustomChant(displayName, primaryPhrase, aliases)
            } else {
                val dbId = editing.id.removePrefix(Chant.CUSTOM_ID_PREFIX).toLongOrNull()
                if (dbId != null) {
                    updateCustomChant(dbId, displayName, primaryPhrase, aliases)
                }
            }
        }
        _state.value = _state.value.copy(chantEditor = null)
    }

    fun onDeleteCustomChantRequested(chant: Chant) {
        if (!chant.isCustom) return
        _state.value = _state.value.copy(chantPendingDelete = chant)
    }

    fun onDeleteCustomChantDismissed() {
        _state.value = _state.value.copy(chantPendingDelete = null)
    }

    fun onDeleteCustomChantConfirmed() {
        val target = _state.value.chantPendingDelete ?: return
        viewModelScope.launch { deleteCustomChant(target) }
        _state.value = _state.value.copy(chantPendingDelete = null)
    }

    fun clearTransientMessage() {
        _state.value = _state.value.copy(transientMessage = null)
    }

    fun onPermissionDenied() {
        _state.value = _state.value.copy(
            status = SessionStatus.ERROR,
            listening = false,
            transientMessage = null
        )
    }

    override fun onCleared() {
        speechManager.stop()
        super.onCleared()
    }

    private fun handleSpeechEvent(event: SpeechEvent) {
        when (event) {
            SpeechEvent.Listening -> _state.value = _state.value.copy(listening = true)
            SpeechEvent.Paused -> _state.value = _state.value.copy(listening = false)
            SpeechEvent.Stopped -> _state.value = _state.value.copy(listening = false)
            is SpeechEvent.Partial -> _state.value = _state.value.copy(partialHypothesis = event.text.take(120))
            is SpeechEvent.FinalResult -> Unit
            is SpeechEvent.Counted -> {
                _state.value = _state.value.copy(sessionCount = event.totalInSession)
            }
            is SpeechEvent.RecoverableError -> Unit
            is SpeechEvent.FatalError -> {
                _state.value = _state.value.copy(
                    status = SessionStatus.ERROR,
                    listening = false,
                    speechAvailable = false
                )
            }
        }
    }
}
