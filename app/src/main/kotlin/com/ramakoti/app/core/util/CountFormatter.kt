package com.ramakoti.app.core.util

import java.text.NumberFormat
import java.util.Locale

/** Locale-aware number formatting helpers. */
object CountFormatter {
    fun format(value: Int): String = NumberFormat.getIntegerInstance(Locale.getDefault()).format(value.toLong())
    fun format(value: Long): String = NumberFormat.getIntegerInstance(Locale.getDefault()).format(value)
}
