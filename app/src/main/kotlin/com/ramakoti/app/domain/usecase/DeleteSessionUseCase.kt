package com.ramakoti.app.domain.usecase

import com.ramakoti.app.domain.model.ChantSession
import com.ramakoti.app.domain.repository.SessionRepository
import javax.inject.Inject

class DeleteSessionUseCase @Inject constructor(
    private val sessionRepository: SessionRepository
) {
    suspend operator fun invoke(session: ChantSession) {
        sessionRepository.deleteSession(session)
    }
}
