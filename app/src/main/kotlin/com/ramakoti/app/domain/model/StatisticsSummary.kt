package com.ramakoti.app.domain.model

/** Aggregated statistics computed from historical sessions. */
data class StatisticsSummary(
    val totalCount: Int,
    val totalSessions: Int,
    val totalDurationMs: Long,
    val averagePerActiveDay: Int,
    val bestDay: DailyTotal?,
    val currentStreakDays: Int
)
