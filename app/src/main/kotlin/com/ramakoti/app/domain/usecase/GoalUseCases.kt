package com.ramakoti.app.domain.usecase

import com.ramakoti.app.core.util.DateProvider
import com.ramakoti.app.domain.model.Goal
import com.ramakoti.app.domain.repository.GoalRepository
import kotlinx.coroutines.flow.Flow
import javax.inject.Inject

class ObserveActiveGoalUseCase @Inject constructor(
    private val goalRepository: GoalRepository
) {
    operator fun invoke(): Flow<Goal?> = goalRepository.observeActiveGoal()
}

class UpsertGoalUseCase @Inject constructor(
    private val goalRepository: GoalRepository,
    private val dateProvider: DateProvider
) {
    suspend operator fun invoke(target: Int, chantId: String? = null, id: Long = 0L): Long {
        require(target > 0) { "Goal target must be positive." }
        val goal = Goal(
            id = id,
            target = target,
            chantId = chantId,
            createdAtMs = dateProvider.nowMs(),
            completedAtMs = null
        )
        return goalRepository.upsert(goal)
    }
}

class DeleteGoalUseCase @Inject constructor(
    private val goalRepository: GoalRepository
) {
    suspend operator fun invoke(goal: Goal) = goalRepository.delete(goal)
}

class MarkGoalCompletedUseCase @Inject constructor(
    private val goalRepository: GoalRepository,
    private val dateProvider: DateProvider
) {
    suspend operator fun invoke(goal: Goal) {
        if (goal.completedAtMs != null) return
        goalRepository.upsert(goal.copy(completedAtMs = dateProvider.nowMs()))
    }
}
