package com.ramakoti.app.domain.repository

import com.ramakoti.app.domain.model.Goal
import kotlinx.coroutines.flow.Flow

interface GoalRepository {

    fun observeActiveGoal(): Flow<Goal?>

    fun observeAllGoals(): Flow<List<Goal>>

    suspend fun upsert(goal: Goal): Long

    suspend fun deleteAll()

    suspend fun delete(goal: Goal)

    suspend fun replaceAll(goals: List<Goal>)
}
