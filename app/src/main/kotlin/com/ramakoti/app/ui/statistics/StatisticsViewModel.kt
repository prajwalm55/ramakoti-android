package com.ramakoti.app.ui.statistics

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.ramakoti.app.domain.model.DailyTotal
import com.ramakoti.app.domain.model.StatisticsSummary
import com.ramakoti.app.domain.model.StatsRange
import com.ramakoti.app.domain.usecase.ObserveStatisticsUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn
import javax.inject.Inject

@HiltViewModel
class StatisticsViewModel @Inject constructor(
    private val observeStatistics: ObserveStatisticsUseCase
) : ViewModel() {

    data class State(
        val range: StatsRange = StatsRange.DAILY,
        val buckets: List<DailyTotal> = emptyList(),
        val summary: StatisticsSummary = StatisticsSummary(
            totalCount = 0,
            totalSessions = 0,
            totalDurationMs = 0L,
            averagePerActiveDay = 0,
            bestDay = null,
            currentStreakDays = 0
        )
    )

    private val rangeFlow = MutableStateFlow(StatsRange.DAILY)

    @OptIn(ExperimentalCoroutinesApi::class)
    val state: StateFlow<State> = rangeFlow
        .flatMapLatest { range ->
            observeStatistics.observeGroupedTotals(range).combine(observeStatistics.observeSummary()) { buckets, summary ->
                State(range = range, buckets = buckets, summary = summary)
            }
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = State()
        )

    fun setRange(range: StatsRange) {
        rangeFlow.value = range
    }
}
