package com.ramakoti.app.domain.usecase

import com.google.common.truth.Truth.assertThat
import com.ramakoti.app.core.util.DateProvider
import com.ramakoti.app.domain.model.ChantSession
import com.ramakoti.app.domain.repository.SessionRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.test.runTest
import org.junit.Test
import java.time.LocalDate
import java.time.ZoneId
import java.time.ZonedDateTime

class SaveSessionUseCaseTest {

    @Test
    fun `does not persist a zero-count session`() = runTest {
        val repo = RecordingSessionRepository()
        val date = FixedDateProvider(atInstantMs = 1_735_689_600_000L)
        val useCase = SaveSessionUseCase(repo, date)

        val id = useCase(
            chantId = "sri_rama",
            startTimeMs = 0L,
            endTimeMs = 1_000L,
            count = 0
        )

        assertThat(id).isNull()
        assertThat(repo.saved).isEmpty()
    }

    @Test
    fun `persists a positive session with computed duration and date`() = runTest {
        val nowMs = ZonedDateTime.of(2026, 7, 7, 8, 30, 0, 0, ZoneId.of("UTC"))
            .toInstant().toEpochMilli()
        val repo = RecordingSessionRepository()
        val date = FixedDateProvider(atInstantMs = nowMs)
        val useCase = SaveSessionUseCase(repo, date)

        val id = useCase(
            chantId = "om_namah_shivaya",
            startTimeMs = nowMs,
            endTimeMs = nowMs + 65_000L,
            count = 42
        )

        assertThat(id).isEqualTo(1L)
        val saved = repo.saved.single()
        assertThat(saved.count).isEqualTo(42)
        assertThat(saved.durationMs).isEqualTo(65_000L)
        assertThat(saved.chantId).isEqualTo("om_namah_shivaya")
        assertThat(saved.date).isNotEmpty()
    }

    // ---- test doubles -----------------------------------------------------

    private class FixedDateProvider(private val atInstantMs: Long) : DateProvider() {
        override fun nowMs(): Long = atInstantMs
        override fun zone(): ZoneId = ZoneId.of("UTC")
        override fun today(): LocalDate = LocalDate.of(2026, 7, 7)
    }

    private class RecordingSessionRepository : SessionRepository {
        val saved = mutableListOf<ChantSession>()
        override fun observeAllSessions(): Flow<List<ChantSession>> = throw UnsupportedOperationException()
        override fun observeSessionsInRange(fromMs: Long, toMs: Long): Flow<List<ChantSession>> = throw UnsupportedOperationException()
        override fun observeSessionsByDate(date: String): Flow<List<ChantSession>> = throw UnsupportedOperationException()
        override fun observeTodayCount(date: String): Flow<Int> = throw UnsupportedOperationException()
        override fun observeTotalCount(): Flow<Int> = throw UnsupportedOperationException()
        override fun observeDailyTotals(fromMs: Long, toMs: Long): Flow<List<com.ramakoti.app.domain.model.DailyTotal>> = throw UnsupportedOperationException()
        override fun observeAllDailyTotals(): Flow<List<com.ramakoti.app.domain.model.DailyTotal>> = throw UnsupportedOperationException()
        override suspend fun saveSession(session: ChantSession): Long {
            saved += session
            return saved.size.toLong()
        }
        override suspend fun deleteSession(session: ChantSession) { saved.removeAll { it.id == session.id } }
        override suspend fun deleteAll() { saved.clear() }
        override suspend fun replaceAll(sessions: List<ChantSession>) { saved.clear(); saved.addAll(sessions) }
        override suspend fun countAll(): Int = saved.size
    }
}
