package com.ramakoti.app.ui.goal

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.ramakoti.app.domain.model.Goal
import com.ramakoti.app.domain.usecase.DeleteGoalUseCase
import com.ramakoti.app.domain.usecase.MarkGoalCompletedUseCase
import com.ramakoti.app.domain.usecase.ObserveActiveGoalUseCase
import com.ramakoti.app.domain.usecase.ObserveTotalCountUseCase
import com.ramakoti.app.domain.usecase.UpsertGoalUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class GoalsViewModel @Inject constructor(
    observeActiveGoal: ObserveActiveGoalUseCase,
    observeTotalCount: ObserveTotalCountUseCase,
    private val upsertGoal: UpsertGoalUseCase,
    private val deleteGoal: DeleteGoalUseCase,
    private val markCompleted: MarkGoalCompletedUseCase
) : ViewModel() {

    data class State(
        val goal: Goal? = null,
        val currentTotal: Int = 0,
        val editorVisible: Boolean = false,
        val deleteConfirmVisible: Boolean = false
    )

    private val editorVisible = MutableStateFlow(false)
    private val deleteConfirmVisible = MutableStateFlow(false)

    val state: StateFlow<State> = combine(
        observeActiveGoal(),
        observeTotalCount(),
        editorVisible,
        deleteConfirmVisible
    ) { goal, total, editor, deleteConfirm ->
        if (goal != null && goal.completedAtMs == null && total >= goal.target) {
            viewModelScope.launch { markCompleted(goal) }
        }
        State(
            goal = goal,
            currentTotal = total,
            editorVisible = editor,
            deleteConfirmVisible = deleteConfirm
        )
    }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = State()
        )

    fun showEditor() { editorVisible.value = true }
    fun hideEditor() { editorVisible.value = false }

    fun submitGoal(target: Int) {
        if (target <= 0) return
        val existingId = state.value.goal?.id ?: 0L
        viewModelScope.launch {
            upsertGoal(target = target, chantId = null, id = existingId)
            editorVisible.value = false
        }
    }

    fun requestDelete() { deleteConfirmVisible.value = true }
    fun dismissDelete() { deleteConfirmVisible.value = false }
    fun confirmDelete() {
        val g = state.value.goal ?: return
        deleteConfirmVisible.value = false
        viewModelScope.launch { deleteGoal(g) }
    }
}
