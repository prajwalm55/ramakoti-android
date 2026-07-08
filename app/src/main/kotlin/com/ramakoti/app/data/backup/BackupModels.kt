package com.ramakoti.app.data.backup

import kotlinx.serialization.Serializable

/**
 * Wire format for exported / imported backups.
 *
 * Kept internal to the data layer — the app never exposes these directly.
 * `version` allows the app to reject / migrate older formats in the future.
 */
@Serializable
data class BackupPayload(
    val version: Int = 2,
    val exportedAtMs: Long,
    val sessions: List<SessionRecord>,
    val goals: List<GoalRecord>,
    val customChants: List<CustomChantRecord> = emptyList(),
    val preferences: PreferencesRecord? = null
)

@Serializable
data class CustomChantRecord(
    val id: Long,
    val displayName: String,
    val primaryPhrase: String,
    val aliases: List<String> = emptyList(),
    val createdAtMs: Long
)

@Serializable
data class SessionRecord(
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

@Serializable
data class GoalRecord(
    val id: Long,
    val target: Int,
    val chantId: String? = null,
    val createdAtMs: Long,
    val completedAtMs: Long? = null
)

@Serializable
data class PreferencesRecord(
    val themeMode: String,
    val useDynamicColor: Boolean,
    val selectedChantId: String,
    val hapticsEnabled: Boolean,
    val soundEnabled: Boolean,
    val reminderEnabled: Boolean,
    val reminderHour: Int,
    val reminderMinute: Int,
    val language: String
)
