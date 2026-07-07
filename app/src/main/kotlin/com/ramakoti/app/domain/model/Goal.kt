package com.ramakoti.app.domain.model

/**
 * A user-defined chanting goal.
 *
 * @property target total number of chants aimed for.
 * @property chantId optional chant scope; null means "any chant".
 * @property completedAtMs epoch millis when the goal was hit (null while active).
 */
data class Goal(
    val id: Long,
    val target: Int,
    val chantId: String?,
    val createdAtMs: Long,
    val completedAtMs: Long?
)
