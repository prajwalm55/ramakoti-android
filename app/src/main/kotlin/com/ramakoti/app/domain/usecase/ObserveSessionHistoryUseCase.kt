package com.ramakoti.app.domain.usecase

import com.ramakoti.app.core.util.DateProvider
import com.ramakoti.app.domain.model.ChantSession
import com.ramakoti.app.domain.model.HistoryFilter
import com.ramakoti.app.domain.repository.SessionRepository
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
import java.time.temporal.WeekFields
import java.util.Locale
import javax.inject.Inject

class ObserveSessionHistoryUseCase @Inject constructor(
    private val sessionRepository: SessionRepository,
    private val dateProvider: DateProvider
) {

    @OptIn(ExperimentalCoroutinesApi::class)
    operator fun invoke(filter: HistoryFilter): Flow<List<ChantSession>> {
        val (fromMs, toMs) = filterToRange(filter)
        return if (fromMs == null || toMs == null) sessionRepository.observeAllSessions()
        else flowOf(Unit).flatMapLatest {
            sessionRepository.observeSessionsInRange(fromMs, toMs)
        }
    }

    private fun filterToRange(filter: HistoryFilter): Pair<Long?, Long?> {
        val zone: ZoneId = dateProvider.zone()
        val today: LocalDate = dateProvider.today()
        return when (filter) {
            HistoryFilter.TODAY -> today.toRange(zone)
            HistoryFilter.YESTERDAY -> today.minusDays(1).toRange(zone)
            HistoryFilter.WEEK -> {
                val firstDay = WeekFields.of(Locale.getDefault()).firstDayOfWeek
                val start = today.with(firstDay)
                start.toRange(zone, endDate = today)
            }
            HistoryFilter.MONTH -> {
                val start = today.withDayOfMonth(1)
                start.toRange(zone, endDate = today)
            }
            HistoryFilter.ALL -> null to null
        }
    }

    private fun LocalDate.toRange(zone: ZoneId, endDate: LocalDate = this): Pair<Long, Long> {
        val startMs = atStartOfDay(zone).toInstant().toEpochMilli()
        val endMs = endDate.atTime(LocalTime.MAX).atZone(zone).toInstant().toEpochMilli()
        return startMs to endMs
    }
}
