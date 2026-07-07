package com.ramakoti.app.core.reminder

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import dagger.hilt.android.AndroidEntryPoint
import javax.inject.Inject

/**
 * Rescheduling receiver — fired after boot completes or the app is upgraded.
 *
 * WorkManager retains its unique work name across most events, but this
 * receiver acts as a belt-and-braces safeguard for locked-boot and
 * MY_PACKAGE_REPLACED broadcasts.
 */
@AndroidEntryPoint
class BootReceiver : BroadcastReceiver() {

    @Inject lateinit var scheduler: ReminderScheduler

    override fun onReceive(context: Context, intent: Intent) {
        when (intent.action) {
            Intent.ACTION_BOOT_COMPLETED,
            Intent.ACTION_LOCKED_BOOT_COMPLETED,
            Intent.ACTION_MY_PACKAGE_REPLACED -> scheduler.reconcileFromPreferences()
        }
    }
}
