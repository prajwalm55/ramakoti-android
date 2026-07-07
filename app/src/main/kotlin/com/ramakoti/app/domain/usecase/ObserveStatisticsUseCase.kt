package com.ramakoti.app.domain.usecase

import com.ramakoti.app.core.util.DateProvider
import com.ramakoti.app.domain.model.DailyTotal
import com.ramakoti.app.domain.model.StatisticsSummary
import com.ramakoti.app.domain.model.StatsRange
import com.ramakoti.app.domain.repository.SessionRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.time.LocalDate
import java.time.YearMonth
import java.time.temporal.ChronoUnit
import java.time.temporal.WeekFields
import java.util.Locale
import javax.inject.Inject

class ObserveStatisticsUseCase @Inject constructor(
    private val sessionRepository: SessionRepository,
    private val dateProvider: DateProvider
) {

    /** Groups daily totals into buckets matching [range]. */
    fun observeGroupedTotals(range: StatsRange): Flow<List<DailyTotal>> =
        sessionRepository.observeAllDailyTotals().map { rows ->
            when (range) {
                StatsRange.DAILY -> lastNDaysFilled(rows, days = 30)
                StatsRange.WEEKLY -> groupByWeek(rows, weeks = 12)
                StatsRange.MONTHLY -> groupByMonth(rows, months = 12)
                StatsRange.YEARLY -> groupByYear(rows, years = 5)
            }
        }

    fun observeSummary(): Flow<StatisticsSummary> =
        sessionRepository.observeAllDailyTotals().map { rows ->
            val totalCount = rows.sumOf { it.count }
            val totalSessions = rows.sumOf { it.sessions }
            val totalDuration = rows.sumOf { it.durationMs }
            val average = if (rows.isEmpty()) 0 else totalCount / rows.size
            val best = rows.maxByOrNull { it.count }
            val streak = currentStreak(rows)
            StatisticsSummary(
                totalCount = totalCount,
                totalSessions = totalSessions,
                totalDurationMs = totalDuration,
                averagePerActiveDay = average,
                bestDay = best,
                currentStreakDays = streak
            )
        }

    private fun lastNDaysFilled(rows: List<DailyTotal>, days: Int): List<DailyTotal> {
        val map = rows.associateBy { it.date }
        val today = dateProvider.today()
        return (days - 1 downTo 0).map { offset ->
            val d = today.minusDays(offset.toLong()).format(DateProvider.ISO_DATE)
            map[d] ?: DailyTotal(d, 0, 0, 0L)
        }
    }

    private fun groupByWeek(rows: List<DailyTotal>, weeks: Int): List<DailyTotal> {
        val firstDay = WeekFields.of(Locale.getDefault()).firstDayOfWeek
        val bucket = { d: LocalDate ->
            d.with(firstDay).format(DateProvider.ISO_DATE)
        }
        val today = dateProvider.today()
        val keys = (weeks - 1 downTo 0).map { i ->
            bucket(today.minusWeeks(i.toLong()))
        }
        val grouped = rows
            .groupBy { row -> bucket(LocalDate.parse(row.date, DateProvider.ISO_DATE)) }
            .mapValues { (k, list) ->
                DailyTotal(
                    date = k,
                    count = list.sumOf { it.count },
                    sessions = list.sumOf { it.sessions },
                    durationMs = list.sumOf { it.durationMs }
                )
            }
        return keys.map { grouped[it] ?: DailyTotal(it, 0, 0, 0L) }
    }

    private fun groupByMonth(rows: List<DailyTotal>, months: Int): List<DailyTotal> {
        val today = dateProvider.today()
        val format = { m: YearMonth -> m.atDay(1).format(DateProvider.ISO_DATE) }
        val keys = (months - 1 downTo 0).map { i ->
            format(YearMonth.from(today).minusMonths(i.toLong()))
        }
        val grouped = rows
            .groupBy { row -> format(YearMonth.from(LocalDate.parse(row.date, DateProvider.ISO_DATE))) }
            .mapValues { (k, list) ->
                DailyTotal(
                    date = k,
                    count = list.sumOf { it.count },
                    sessions = list.sumOf { it.sessions },
                    durationMs = list.sumOf { it.durationMs }
                )
            }
        return keys.map { grouped[it] ?: DailyTotal(it, 0, 0, 0L) }
    }

    private fun groupByYear(rows: List<DailyTotal>, years: Int): List<DailyTotal> {
        val today = dateProvider.today()
        val format = { y: Int -> "$y-01-01" }
        val keys = (years - 1 downTo 0).map { i -> format(today.year - i) }
        val grouped = rows
            .groupBy { row -> "${LocalDate.parse(row.date, DateProvider.ISO_DATE).year}-01-01" }
            .mapValues { (k, list) ->
                DailyTotal(
                    date = k,
                    count = list.sumOf { it.count },
                    sessions = list.sumOf { it.sessions },
                    durationMs = list.sumOf { it.durationMs }
                )
            }
        return keys.map { grouped[it] ?: DailyTotal(it, 0, 0, 0L) }
    }

    private fun currentStreak(rows: List<DailyTotal>): Int {
        if (rows.isEmpty()) return 0
        val activeDates = rows.asSequence()
            .filter { it.count > 0 }
            .mapNotNull { runCatching { LocalDate.parse(it.date, DateProvider.ISO_DATE) }.getOrNull() }
            .toSortedSet()
        if (activeDates.isEmpty()) return 0

        var streak = 0
        var day = dateProvider.today()
        // Allow "not chanted yet today" if yesterday was active.
        if (!activeDates.contains(day)) day = day.minusDays(1)
        while (activeDates.contains(day)) {
            streak++
            day = day.minusDays(1)
            if (ChronoUnit.DAYS.between(day, dateProvider.today()) > 3_650) break
        }
        return streak
    }
}
