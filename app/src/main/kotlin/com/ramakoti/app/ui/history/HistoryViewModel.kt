package com.ramakoti.app.ui.history

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.ramakoti.app.domain.model.Chant
import com.ramakoti.app.domain.model.ChantSession
import com.ramakoti.app.domain.model.HistoryFilter
import com.ramakoti.app.domain.usecase.DeleteSessionUseCase
import com.ramakoti.app.domain.usecase.ObserveAllChantsUseCase
import com.ramakoti.app.domain.usecase.ObserveSessionHistoryUseCase
import com.ramakoti.app.domain.usecase.RestoreSessionUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

/**
 * ViewModel for the history screen.
 *
 * Combines the current [HistoryFilter], the observed session list, the
 * pending-delete confirmation target, and the last-deleted session for the
 * undo snackbar.
 */
@HiltViewModel
class HistoryViewModel @Inject constructor(
    private val observeHistory: ObserveSessionHistoryUseCase,
    private val observeAllChants: ObserveAllChantsUseCase,
    private val deleteSessionUseCase: DeleteSessionUseCase,
    private val restoreSessionUseCase: RestoreSessionUseCase
) : ViewModel() {

    data class State(
        val filter: HistoryFilter = HistoryFilter.TODAY,
        val sessions: List<ChantSession> = emptyList(),
        val chantsById: Map<String, Chant> = emptyMap(),
        val recentlyDeleted: ChantSession? = null,
        val pendingDelete: ChantSession? = null,
        val isLoading: Boolean = true
    )

    private val filterFlow = MutableStateFlow(HistoryFilter.TODAY)
    private val recentlyDeleted = MutableStateFlow<ChantSession?>(null)
    private val pendingDelete = MutableStateFlow<ChantSession?>(null)

    @OptIn(ExperimentalCoroutinesApi::class)
    val state: StateFlow<State> = filterFlow
        .flatMapLatest { filter ->
            combine(
                observeHistory(filter),
                observeAllChants(),
                recentlyDeleted,
                pendingDelete
            ) { sessions, chants, deleted, pending ->
                State(
                    filter = filter,
                    sessions = sessions,
                    chantsById = chants.associateBy { it.id },
                    recentlyDeleted = deleted,
                    pendingDelete = pending,
                    isLoading = false
                )
            }
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = State()
        )

    fun setFilter(filter: HistoryFilter) {
        filterFlow.value = filter
    }

    fun requestDelete(session: ChantSession) {
        pendingDelete.value = session
    }

    fun dismissDelete() {
        pendingDelete.value = null
    }

    fun confirmDelete() {
        val target = pendingDelete.value ?: return
        pendingDelete.value = null
        viewModelScope.launch {
            deleteSessionUseCase(target)
            recentlyDeleted.value = target
        }
    }

    fun undoDelete() {
        val toRestore = recentlyDeleted.value ?: return
        recentlyDeleted.value = null
        viewModelScope.launch { restoreSessionUseCase(toRestore) }
    }

    fun consumeUndo() {
        recentlyDeleted.value = null
    }
}
