package com.ramakoti.app.domain.repository

import com.ramakoti.app.domain.model.ChantSession
import com.ramakoti.app.domain.model.DailyTotal
import kotlinx.coroutines.flow.Flow

/**
 * Access point for persisted chant sessions.
 *
 * All read APIs return cold [Flow]s so callers can observe live counts and
 * history without polling.
 */
interface SessionRepository {

    fun observeAllSessions(): Flow<List<ChantSession>>

    fun observeSessionsInRange(fromMs: Long, toMs: Long): Flow<List<ChantSession>>

    fun observeSessionsByDate(date: String): Flow<List<ChantSession>>

    fun observeTodayCount(date: String): Flow<Int>

    fun observeTotalCount(): Flow<Int>

    fun observeDailyTotals(fromMs: Long, toMs: Long): Flow<List<DailyTotal>>

    fun observeAllDailyTotals(): Flow<List<DailyTotal>>

    suspend fun saveSession(session: ChantSession): Long

    suspend fun deleteSession(session: ChantSession)

    suspend fun deleteAll()

    suspend fun replaceAll(sessions: List<ChantSession>)

    suspend fun countAll(): Int
}
