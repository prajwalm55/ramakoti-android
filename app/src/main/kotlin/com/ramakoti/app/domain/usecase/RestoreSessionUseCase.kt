package com.ramakoti.app.domain.usecase

import com.ramakoti.app.domain.model.ChantSession
import com.ramakoti.app.domain.repository.SessionRepository
import javax.inject.Inject

/**
 * Re-insert a previously deleted session (undo support).
 *
 * Retains the original ID because [SessionRepository.saveSession] uses REPLACE
 * conflict strategy — this keeps foreign keys / references stable in future
 * schema evolutions.
 */
class RestoreSessionUseCase @Inject constructor(
    private val sessionRepository: SessionRepository
) {
    suspend operator fun invoke(session: ChantSession): Long =
        sessionRepository.saveSession(session)
}
