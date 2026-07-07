package com.ramakoti.app.core.util

import java.util.Locale
import java.util.concurrent.TimeUnit

/** Human-readable formatter for millisecond durations shown in the UI. */
object DurationFormatter {

    fun format(durationMs: Long): String {
        val safe = durationMs.coerceAtLeast(0L)
        val hours = TimeUnit.MILLISECONDS.toHours(safe)
        val minutes = TimeUnit.MILLISECONDS.toMinutes(safe) % 60
        val seconds = TimeUnit.MILLISECONDS.toSeconds(safe) % 60
        return when {
            hours > 0 -> String.format(Locale.getDefault(), "%dh %02dm", hours, minutes)
            minutes > 0 -> String.format(Locale.getDefault(), "%dm %02ds", minutes, seconds)
            else -> String.format(Locale.getDefault(), "%ds", seconds)
        }
    }

    fun formatCompact(durationMs: Long): String {
        val safe = durationMs.coerceAtLeast(0L)
        val h = TimeUnit.MILLISECONDS.toHours(safe)
        val m = TimeUnit.MILLISECONDS.toMinutes(safe) % 60
        val s = TimeUnit.MILLISECONDS.toSeconds(safe) % 60
        return String.format(Locale.getDefault(), "%02d:%02d:%02d", h, m, s)
    }
}
