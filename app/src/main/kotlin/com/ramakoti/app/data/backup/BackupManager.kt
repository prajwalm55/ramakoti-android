package com.ramakoti.app.data.backup

import android.content.Context
import android.net.Uri
import com.ramakoti.app.core.util.DateProvider
import com.ramakoti.app.domain.model.ChantSession
import com.ramakoti.app.domain.model.Goal
import com.ramakoti.app.domain.model.ThemeMode
import com.ramakoti.app.domain.model.UserPreferences
import com.ramakoti.app.domain.repository.CustomChantRepository
import com.ramakoti.app.domain.repository.CustomChantSnapshot
import com.ramakoti.app.domain.repository.GoalRepository
import com.ramakoti.app.domain.repository.PreferencesRepository
import com.ramakoti.app.domain.repository.SessionRepository
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Exports and imports the app's essential state as a portable JSON payload.
 *
 * Runs on [Dispatchers.IO] because file I/O must never occur on the main thread.
 * Restore fully replaces existing data — callers should confirm with the user
 * before invoking.
 */
@Singleton
class BackupManager @Inject constructor(
    @ApplicationContext private val context: Context,
    private val sessionRepository: SessionRepository,
    private val goalRepository: GoalRepository,
    private val preferencesRepository: PreferencesRepository,
    private val customChantRepository: CustomChantRepository,
    private val dateProvider: DateProvider,
    private val json: Json
) {

    /** Write the current state to [target] as JSON. Returns row counts on success. */
    suspend fun exportTo(target: Uri): BackupSummary = withContext(Dispatchers.IO) {
        val sessions = sessionRepository.observeAllSessions().first()
        val goals = goalRepository.observeAllGoals().first()
        val prefs = preferencesRepository.preferences.first()
        val customChants = customChantRepository.snapshot()

        val payload = BackupPayload(
            version = CURRENT_VERSION,
            exportedAtMs = dateProvider.nowMs(),
            sessions = sessions.map { it.toRecord() },
            goals = goals.map { it.toRecord() },
            customChants = customChants.map { it.toRecord() },
            preferences = prefs.toRecord()
        )
        val encoded = json.encodeToString(payload)
        context.contentResolver.openOutputStream(target, "wt")?.use { out ->
            out.write(encoded.toByteArray(Charsets.UTF_8))
            out.flush()
        } ?: throw IllegalStateException("Could not open backup destination for writing.")

        BackupSummary(sessions.size, goals.size)
    }

    /** Read a JSON backup from [source] and replace the local state. */
    suspend fun importFrom(source: Uri): BackupSummary = withContext(Dispatchers.IO) {
        val text = context.contentResolver.openInputStream(source)?.use { it.readBytes().toString(Charsets.UTF_8) }
            ?: throw IllegalStateException("Could not open backup source for reading.")
        val payload = json.decodeFromString<BackupPayload>(text)
        // Accept both v1 (no custom chants) and v2+ payloads. Backward compat.
        require(payload.version in SUPPORTED_VERSIONS) {
            "Unsupported backup version ${payload.version}."
        }

        sessionRepository.replaceAll(payload.sessions.map { it.toDomain() })
        goalRepository.replaceAll(payload.goals.map { it.toDomain() })
        customChantRepository.replaceAll(payload.customChants.map { it.toSnapshot() })
        payload.preferences?.let { restorePreferences(it) }

        BackupSummary(payload.sessions.size, payload.goals.size)
    }

    private fun CustomChantSnapshot.toRecord() = CustomChantRecord(
        id = id,
        displayName = displayName,
        primaryPhrase = primaryPhrase,
        aliases = aliases,
        createdAtMs = createdAtMs
    )

    private fun CustomChantRecord.toSnapshot() = CustomChantSnapshot(
        id = id,
        displayName = displayName,
        primaryPhrase = primaryPhrase,
        aliases = aliases,
        createdAtMs = createdAtMs
    )

    private suspend fun restorePreferences(record: PreferencesRecord) {
        preferencesRepository.setThemeMode(runCatching { ThemeMode.valueOf(record.themeMode) }.getOrDefault(ThemeMode.SYSTEM))
        preferencesRepository.setDynamicColor(record.useDynamicColor)
        preferencesRepository.setSelectedChant(record.selectedChantId)
        preferencesRepository.setHaptics(record.hapticsEnabled)
        preferencesRepository.setSound(record.soundEnabled)
        preferencesRepository.setReminderEnabled(record.reminderEnabled)
        preferencesRepository.setReminderTime(record.reminderHour, record.reminderMinute)
        preferencesRepository.setLanguage(record.language)
    }

    private fun ChantSession.toRecord() = SessionRecord(
        id = id,
        chantId = chantId,
        date = date,
        startTimeMs = startTimeMs,
        endTimeMs = endTimeMs,
        durationMs = durationMs,
        count = count,
        createdAtMs = createdAtMs,
        updatedAtMs = updatedAtMs
    )

    private fun SessionRecord.toDomain() = ChantSession(
        id = id,
        chantId = chantId,
        date = date,
        startTimeMs = startTimeMs,
        endTimeMs = endTimeMs,
        durationMs = durationMs,
        count = count,
        createdAtMs = createdAtMs,
        updatedAtMs = updatedAtMs
    )

    private fun Goal.toRecord() = GoalRecord(
        id = id,
        target = target,
        chantId = chantId,
        createdAtMs = createdAtMs,
        completedAtMs = completedAtMs
    )

    private fun GoalRecord.toDomain() = Goal(
        id = id,
        target = target,
        chantId = chantId,
        createdAtMs = createdAtMs,
        completedAtMs = completedAtMs
    )

    private fun UserPreferences.toRecord() = PreferencesRecord(
        themeMode = themeMode.name,
        useDynamicColor = useDynamicColor,
        selectedChantId = selectedChantId,
        hapticsEnabled = hapticsEnabled,
        soundEnabled = soundEnabled,
        reminderEnabled = reminderEnabled,
        reminderHour = reminderHour,
        reminderMinute = reminderMinute,
        language = language
    )

    data class BackupSummary(val sessions: Int, val goals: Int)

    companion object {
        const val CURRENT_VERSION = 2
        private val SUPPORTED_VERSIONS = setOf(1, 2)
    }
}
