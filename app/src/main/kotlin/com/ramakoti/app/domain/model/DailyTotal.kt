package com.ramakoti.app.domain.model

/** Aggregated chant count per calendar date. */
data class DailyTotal(
    val date: String,
    val count: Int,
    val sessions: Int,
    val durationMs: Long
)
