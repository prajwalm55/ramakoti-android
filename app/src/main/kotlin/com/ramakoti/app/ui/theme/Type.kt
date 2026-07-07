package com.ramakoti.app.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.LineHeightStyle
import androidx.compose.ui.unit.sp

/**
 * Material 3 typography scale tuned for readability and a spiritual, calm feel.
 *
 * Font sizes are slightly larger than defaults and headline weights are bolder
 * so the app remains legible for older devotees.
 */
private val defaultLineHeightStyle = LineHeightStyle(
    alignment = LineHeightStyle.Alignment.Center,
    trim = LineHeightStyle.Trim.None
)

private val display = TextStyle(
    fontFamily = FontFamily.Default,
    fontWeight = FontWeight.SemiBold,
    lineHeightStyle = defaultLineHeightStyle
)

private val headline = TextStyle(
    fontFamily = FontFamily.Default,
    fontWeight = FontWeight.SemiBold,
    lineHeightStyle = defaultLineHeightStyle
)

private val title = TextStyle(
    fontFamily = FontFamily.Default,
    fontWeight = FontWeight.SemiBold,
    lineHeightStyle = defaultLineHeightStyle
)

private val body = TextStyle(
    fontFamily = FontFamily.Default,
    fontWeight = FontWeight.Normal,
    lineHeightStyle = defaultLineHeightStyle
)

private val label = TextStyle(
    fontFamily = FontFamily.Default,
    fontWeight = FontWeight.Medium,
    lineHeightStyle = defaultLineHeightStyle
)

val RamakotiTypography = Typography(
    displayLarge = display.copy(fontSize = 57.sp, lineHeight = 64.sp, letterSpacing = (-0.25).sp),
    displayMedium = display.copy(fontSize = 45.sp, lineHeight = 52.sp),
    displaySmall = display.copy(fontSize = 36.sp, lineHeight = 44.sp),

    headlineLarge = headline.copy(fontSize = 32.sp, lineHeight = 40.sp),
    headlineMedium = headline.copy(fontSize = 28.sp, lineHeight = 36.sp),
    headlineSmall = headline.copy(fontSize = 24.sp, lineHeight = 32.sp),

    titleLarge = title.copy(fontSize = 22.sp, lineHeight = 28.sp),
    titleMedium = title.copy(fontSize = 17.sp, lineHeight = 24.sp, letterSpacing = 0.15.sp),
    titleSmall = title.copy(fontSize = 14.sp, lineHeight = 20.sp, letterSpacing = 0.1.sp),

    bodyLarge = body.copy(fontSize = 17.sp, lineHeight = 24.sp, letterSpacing = 0.5.sp),
    bodyMedium = body.copy(fontSize = 15.sp, lineHeight = 22.sp, letterSpacing = 0.25.sp),
    bodySmall = body.copy(fontSize = 13.sp, lineHeight = 18.sp, letterSpacing = 0.4.sp),

    labelLarge = label.copy(fontSize = 15.sp, lineHeight = 20.sp, letterSpacing = 0.1.sp),
    labelMedium = label.copy(fontSize = 13.sp, lineHeight = 16.sp, letterSpacing = 0.5.sp),
    labelSmall = label.copy(fontSize = 12.sp, lineHeight = 16.sp, letterSpacing = 0.5.sp)
)
