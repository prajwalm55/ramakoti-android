package com.ramakoti.app.core.reminder

import android.content.Context
import androidx.work.Constraints
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import com.ramakoti.app.di.ApplicationScope
import com.ramakoti.app.domain.repository.PreferencesRepository
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import java.time.Duration
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.ZoneId
import java.util.concurrent.TimeUnit
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Schedules a daily reminder using WorkManager, respecting the user's stored
 * preference for enabled state and time-of-day.
 *
 * Called both at process start (to reconcile) and every time preferences change.
 */
@Singleton
class ReminderScheduler @Inject constructor(
    @ApplicationContext private val context: Context,
    private val preferencesRepository: PreferencesRepository,
    @ApplicationScope private val scope: CoroutineScope
) {

    /** Read preferences once and (re)schedule / cancel accordingly. */
    fun reconcileFromPreferences() {
        scope.launch {
            val prefs = preferencesRepository.preferences.first()
            if (prefs.reminderEnabled) {
                schedule(prefs.reminderHour, prefs.reminderMinute)
            } else {
                cancel()
            }
        }
    }

    fun schedule(hour: Int, minute: Int) {
        val delay = initialDelay(hour, minute)
        val constraints = Constraints.Builder().build()
        val work = PeriodicWorkRequestBuilder<ReminderWorker>(1, TimeUnit.DAYS)
            .setInitialDelay(delay.toMillis(), TimeUnit.MILLISECONDS)
            .setConstraints(constraints)
            .addTag(WORK_TAG)
            .build()
        WorkManager.getInstance(context).enqueueUniquePeriodicWork(
            WORK_NAME,
            ExistingPeriodicWorkPolicy.UPDATE,
            work
        )
    }

    fun cancel() {
        WorkManager.getInstance(context).cancelUniqueWork(WORK_NAME)
    }

    private fun initialDelay(hour: Int, minute: Int): Duration {
        val zone = ZoneId.systemDefault()
        val now = LocalDateTime.now(zone)
        var next = LocalDateTime.of(LocalDate.now(zone), LocalTime.of(hour.coerceIn(0, 23), minute.coerceIn(0, 59)))
        if (!next.isAfter(now)) next = next.plusDays(1)
        return Duration.between(now, next)
    }

    companion object {
        internal const val WORK_NAME = "ramakoti_daily_reminder"
        internal const val WORK_TAG = "ramakoti_reminder"
    }
}
