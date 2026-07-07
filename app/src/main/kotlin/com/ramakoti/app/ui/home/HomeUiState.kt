package com.ramakoti.app.ui.home

import com.ramakoti.app.domain.model.Chant
import com.ramakoti.app.domain.model.Chants

/**
 * Immutable state exposed by [HomeViewModel] and consumed by [HomeScreen].
 */
data class HomeUiState(
    val selectedChant: Chant = Chants.DEFAULT,
    val sessionCount: Int = 0,
    val todayCount: Int = 0,
    val totalCount: Int = 0,
    val status: SessionStatus = SessionStatus.IDLE,
    val listening: Boolean = false,
    val partialHypothesis: String = "",
    val chantPickerVisible: Boolean = false,
    val resetDialogVisible: Boolean = false,
    val transientMessage: String? = null,
    val speechAvailable: Boolean = true,
    val hapticsEnabled: Boolean = true
)

enum class SessionStatus { IDLE, RUNNING, PAUSED, ERROR }
