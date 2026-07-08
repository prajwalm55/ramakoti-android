package com.ramakoti.app

import android.app.Application
import androidx.hilt.work.HiltWorkerFactory
import androidx.work.Configuration
import com.ramakoti.app.core.reminder.ReminderScheduler
import com.ramakoti.app.data.speech.SpeechRecognitionManager
import dagger.hilt.android.HiltAndroidApp
import javax.inject.Inject

/**
 * Application entry point.
 *
 * Bootstraps Hilt, wires the Hilt-aware [HiltWorkerFactory] into WorkManager,
 * schedules the daily reminder from persisted preferences, and restores audio
 * streams if the previous process died while beep suppression was active.
 */
@HiltAndroidApp
class RamakotiApp : Application(), Configuration.Provider {

    @Inject lateinit var workerFactory: HiltWorkerFactory
    @Inject lateinit var reminderScheduler: ReminderScheduler
    @Inject lateinit var speechRecognitionManager: SpeechRecognitionManager

    override val workManagerConfiguration: Configuration
        get() = Configuration.Builder()
            .setWorkerFactory(workerFactory)
            .setMinimumLoggingLevel(if (BuildConfig.DEBUG) android.util.Log.DEBUG else android.util.Log.INFO)
            .build()

    override fun onCreate() {
        super.onCreate()
        // If we crashed while beep streams were muted, restore only the
        // streams we ourselves muted.
        speechRecognitionManager.ensureBeepStreamsRestored()
        reminderScheduler.reconcileFromPreferences()
    }
}
