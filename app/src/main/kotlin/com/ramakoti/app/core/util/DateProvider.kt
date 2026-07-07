package com.ramakoti.app.core.util

import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Testable wrapper around wall-clock time.
 *
 * All code paths that need "now" must depend on [DateProvider] rather than
 * calling [System.currentTimeMillis] directly.
 */
@Singleton
open class DateProvider @Inject constructor() {
    open fun nowMs(): Long = System.currentTimeMillis()
    open fun zone(): ZoneId = ZoneId.systemDefault()
    open fun today(): LocalDate = LocalDate.now(zone())

    fun format(dateMs: Long): String = LocalDate
        .ofInstant(Instant.ofEpochMilli(dateMs), zone())
        .format(ISO_DATE)

    fun formatToday(): String = today().format(ISO_DATE)

    companion object {
        val ISO_DATE: DateTimeFormatter = DateTimeFormatter.ISO_LOCAL_DATE
    }
}
