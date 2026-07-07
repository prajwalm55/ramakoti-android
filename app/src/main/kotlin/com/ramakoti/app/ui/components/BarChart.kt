package com.ramakoti.app.ui.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlin.math.max

/**
 * A single data point rendered by [BarChart].
 *
 * @param label short axis label (e.g. "Mon", "05", "Aug").
 * @param value raw numeric height of the bar.
 */
data class BarDatum(val label: String, val value: Int)

/**
 * Compose-native bar chart with rounded top-caps and inline value / axis labels.
 *
 * Uses a linear gradient from primary → secondary for a warm spiritual look
 * that matches the rest of the design system.
 */
@Composable
fun BarChart(
    data: List<BarDatum>,
    modifier: Modifier = Modifier,
    height: Dp = 220.dp,
    barColor: Color = MaterialTheme.colorScheme.primary,
    barGradientEnd: Color = MaterialTheme.colorScheme.tertiary,
    axisColor: Color = MaterialTheme.colorScheme.onSurfaceVariant,
    labelStyle: TextStyle = MaterialTheme.typography.labelSmall
) {
    val textMeasurer = rememberTextMeasurer()
    val progress by animateFloatAsState(
        targetValue = if (data.isEmpty()) 0f else 1f,
        animationSpec = tween(durationMillis = 500),
        label = "bar-chart-progress"
    )

    Box(modifier = modifier.height(height)) {
        if (data.isEmpty()) return@Box
        Canvas(modifier = Modifier.fillMaxSize()) {
            val labelPaddingPx = 24f
            val chartHeight = size.height - labelPaddingPx - 4f
            val maxValue = max(1, data.maxOf { it.value })
            val barSpacing = 6f
            val totalSpacing = barSpacing * (data.size - 1).coerceAtLeast(0)
            val barWidth = ((size.width - totalSpacing) / data.size).coerceAtLeast(1f)

            data.forEachIndexed { index, datum ->
                val x = index * (barWidth + barSpacing)
                val ratio = datum.value.toFloat() / maxValue
                val fullHeight = chartHeight * ratio.coerceIn(0f, 1f)
                val barHeight = fullHeight * progress
                val y = chartHeight - barHeight
                if (barHeight > 0f) {
                    drawRoundRect(
                        brush = Brush.verticalGradient(
                            colors = listOf(barColor, barGradientEnd),
                            startY = y,
                            endY = chartHeight
                        ),
                        topLeft = Offset(x, y),
                        size = Size(barWidth, barHeight),
                        cornerRadius = CornerRadius(barWidth * 0.35f, barWidth * 0.35f)
                    )
                }

                // Axis label.
                val layout = textMeasurer.measure(
                    AnnotatedString(datum.label),
                    style = labelStyle.copy(color = axisColor)
                )
                val textX = (x + barWidth / 2f) - layout.size.width / 2f
                drawText(
                    textLayoutResult = layout,
                    topLeft = Offset(textX.coerceAtLeast(0f), chartHeight + 6f)
                )
            }
        }
    }
}
