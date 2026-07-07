package com.ramakoti.app.data.repository

import com.ramakoti.app.data.database.dao.SessionDao
import com.ramakoti.app.data.database.entity.SessionEntity
import com.ramakoti.app.domain.model.ChantSession
import com.ramakoti.app.domain.model.DailyTotal
import com.ramakoti.app.domain.repository.SessionRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Default [SessionRepository] backed by Room.
 *
 * This is a thin adapter around [SessionDao] that maps entities into domain
 * models so higher layers don't depend on Room.
 */
@Singleton
class SessionRepositoryImpl @Inject constructor(
    private val dao: SessionDao
) : SessionRepository {

    override fun observeAllSessions(): Flow<List<ChantSession>> =
        dao.observeAll().map { rows -> rows.map { it.toDomain() } }

    override fun observeSessionsInRange(fromMs: Long, toMs: Long): Flow<List<ChantSession>> =
        dao.observeInRange(fromMs, toMs).map { rows -> rows.map { it.toDomain() } }

    override fun observeSessionsByDate(date: String): Flow<List<ChantSession>> =
        dao.observeByDate(date).map { rows -> rows.map { it.toDomain() } }

    override fun observeTodayCount(date: String): Flow<Int> = dao.observeCountForDate(date)

    override fun observeTotalCount(): Flow<Int> = dao.observeTotalCount()

    override fun observeDailyTotals(fromMs: Long, toMs: Long): Flow<List<DailyTotal>> =
        dao.observeDailyTotals(fromMs, toMs).map { rows ->
            rows.map { DailyTotal(it.date, it.count, it.sessions, it.durationMs) }
        }

    override fun observeAllDailyTotals(): Flow<List<DailyTotal>> =
        dao.observeAllDailyTotals().map { rows ->
            rows.map { DailyTotal(it.date, it.count, it.sessions, it.durationMs) }
        }

    override suspend fun saveSession(session: ChantSession): Long =
        dao.insert(SessionEntity.fromDomain(session))

    override suspend fun deleteSession(session: ChantSession) {
        dao.delete(SessionEntity.fromDomain(session))
    }

    override suspend fun deleteAll() {
        dao.deleteAll()
    }

    override suspend fun replaceAll(sessions: List<ChantSession>) {
        dao.deleteAll()
        dao.insertAll(sessions.map(SessionEntity::fromDomain))
    }

    override suspend fun countAll(): Int = dao.countSessions()
}
