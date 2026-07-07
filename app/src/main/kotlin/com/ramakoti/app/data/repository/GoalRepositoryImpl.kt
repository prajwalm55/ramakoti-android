package com.ramakoti.app.data.repository

import com.ramakoti.app.data.database.dao.GoalDao
import com.ramakoti.app.data.database.entity.GoalEntity
import com.ramakoti.app.domain.model.Goal
import com.ramakoti.app.domain.repository.GoalRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class GoalRepositoryImpl @Inject constructor(
    private val dao: GoalDao
) : GoalRepository {

    override fun observeActiveGoal(): Flow<Goal?> =
        dao.observeActive().map { it?.toDomain() }

    override fun observeAllGoals(): Flow<List<Goal>> =
        dao.observeAll().map { rows -> rows.map { it.toDomain() } }

    override suspend fun upsert(goal: Goal): Long =
        dao.upsert(GoalEntity.fromDomain(goal))

    override suspend fun deleteAll() {
        dao.deleteAll()
    }

    override suspend fun delete(goal: Goal) {
        dao.delete(GoalEntity.fromDomain(goal))
    }

    override suspend fun replaceAll(goals: List<Goal>) {
        dao.deleteAll()
        dao.insertAll(goals.map(GoalEntity::fromDomain))
    }
}
