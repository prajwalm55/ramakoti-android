package com.ramakoti.app.domain.usecase

import com.ramakoti.app.core.util.DateProvider
import com.ramakoti.app.domain.repository.SessionRepository
import kotlinx.coroutines.flow.Flow
import javax.inject.Inject

class ObserveTodayCountUseCase @Inject constructor(
    private val sessionRepository: SessionRepository,
    private val dateProvider: DateProvider
) {
    operator fun invoke(): Flow<Int> =
        sessionRepository.observeTodayCount(dateProvider.formatToday())
}
