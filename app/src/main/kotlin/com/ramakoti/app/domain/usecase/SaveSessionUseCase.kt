package com.ramakoti.app.domain.usecase

import com.ramakoti.app.core.util.DateProvider
import com.ramakoti.app.domain.model.ChantSession
import com.ramakoti.app.domain.repository.SessionRepository
import javax.inject.Inject

/**
 * Persist a completed chanting session.
 *
 * A session with zero counts is ignored — history is only for productive
 * sessions, matching the PRD's "no data loss" guarantee for meaningful state.
 */
class SaveSessionUseCase @Inject constructor(
    private val sessionRepository: SessionRepository,
    private val dateProvider: DateProvider
) {
    suspend operator fun invoke(
        chantId: String,
        startTimeMs: Long,
        endTimeMs: Long,
        count: Int
    ): Long? {
        if (count <= 0) return null
        val now = dateProvider.nowMs()
        val duration = (endTimeMs - startTimeMs).coerceAtLeast(0L)
        val session = ChantSession(
            id = 0L,
            chantId = chantId,
            date = dateProvider.format(startTimeMs),
            startTimeMs = startTimeMs,
            endTimeMs = endTimeMs,
            durationMs = duration,
            count = count,
            createdAtMs = now,
            updatedAtMs = now
        )
        return sessionRepository.saveSession(session)
    }
}
