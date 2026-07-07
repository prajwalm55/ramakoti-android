package com.ramakoti.app.domain.model

/**
 * A completed chanting session — the atomic unit of history.
 *
 * All timestamps are epoch millis (UTC).
 */
data class ChantSession(
    val id: Long,
    val chantId: String,
    val date: String,
    val startTimeMs: Long,
    val endTimeMs: Long,
    val durationMs: Long,
    val count: Int,
    val createdAtMs: Long,
    val updatedAtMs: Long
)
