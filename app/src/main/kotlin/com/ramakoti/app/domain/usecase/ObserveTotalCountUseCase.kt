package com.ramakoti.app.domain.usecase

import com.ramakoti.app.domain.repository.SessionRepository
import kotlinx.coroutines.flow.Flow
import javax.inject.Inject

class ObserveTotalCountUseCase @Inject constructor(
    private val sessionRepository: SessionRepository
) {
    operator fun invoke(): Flow<Int> = sessionRepository.observeTotalCount()
}
