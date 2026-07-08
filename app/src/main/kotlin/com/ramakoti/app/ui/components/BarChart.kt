package com.ramakoti.app.ui.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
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
 * Compose-native bar chart with bars drawn on a [Canvas] and axis labels in a
 * matching [Row], so each label sits directly under its bar with even spacing.
 *
 * Labels are thinned when there are many bars (typical for Daily). First and
 * last labels always remain visible.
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
    if (data.isEmpty()) {
        Spacer(modifier = modifier.height(height))
        return
    }

    val progress by animateFloatAsState(
        targetValue = 1f,
        animationSpec = tween(durationMillis = 500),
        label = "bar-chart-progress"
    )
    val maxValue = max(1, data.maxOf { it.value })
    val labelIndexes = visibleLabelIndexes(data.size)

    Column(modifier = modifier.height(height)) {
        // Bars area.
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .padding(horizontal = 2.dp)
        ) {
            val barGap = when {
                data.size <= 12 -> 6f
                data.size <= 20 -> 3f
                else -> 2f
            }
            val totalGap = barGap * (data.size - 1).coerceAtLeast(0)
            val barWidth = ((size.width - totalGap) / data.size).coerceAtLeast(1f)
            val chartBottom = size.height

            data.forEachIndexed { index, datum ->
                val x = index * (barWidth + barGap)
                val barHeight = chartBottom * (datum.value.toFloat() / maxValue) * progress
                if (barHeight <= 0f) return@forEachIndexed
                val y = chartBottom - barHeight
                drawRoundRect(
                    brush = Brush.verticalGradient(
                        colors = listOf(barColor, barGradientEnd),
                        startY = y,
                        endY = chartBottom
                    ),
                    topLeft = Offset(x, y),
                    size = Size(barWidth, barHeight),
                    cornerRadius = CornerRadius(
                        x = (barWidth * 0.4f).coerceAtMost(8f),
                        y = (barWidth * 0.4f).coerceAtMost(8f)
                    )
                )
            }
        }

        Spacer(Modifier.height(6.dp))

        // Axis labels — one cell per bar, same horizontal distribution as the Canvas.
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(18.dp)
                .padding(horizontal = 2.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            data.forEachIndexed { index, datum ->
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight(),
                    contentAlignment = Alignment.Center
                ) {
                    if (index in labelIndexes) {
                        Text(
                            text = datum.label,
                            style = labelStyle,
                            color = axisColor,
                            maxLines = 1,
                            softWrap = false,
                            overflow = TextOverflow.Clip,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            }
        }
    }
}

/**
 * Picks a sparse, evenly distributed set of label indexes.
 *
 * Always includes the first and last indexes. For dense charts (Daily = 30),
 * targets about 5–7 readable labels with even gaps.
 */
private fun visibleLabelIndexes(count: Int): Set<Int> {
    if (count <= 0) return emptySet()
    if (count == 1) return setOf(0)
    if (count <= 7) return (0 until count).toSet()

    val targetLabels = when {
        count <= 12 -> 6
        count <= 20 -> 5
        else -> 6
    }
    val step = ((count - 1).toFloat() / (targetLabels - 1)).coerceAtLeast(1f)
    val indexes = linkedSetOf<Int>()
    var cursor = 0f
    repeat(targetLabels) {
        indexes.add(cursor.toInt().coerceIn(0, count - 1))
        cursor += step
    }
    indexes.add(0)
    indexes.add(count - 1)

    // Remove near-duplicates that can still collide at the ends.
    val sorted = indexes.sorted()
    val minGap = max(1, count / (targetLabels * 2))
    val cleaned = mutableListOf<Int>()
    sorted.forEach { index ->
        val previous = cleaned.lastOrNull()
        if (previous == null || index - previous >= minGap || index == count - 1) {
            if (index == count - 1 && cleaned.isNotEmpty() && index - cleaned.last() < minGap) {
                cleaned.removeAt(cleaned.lastIndex)
            }
            cleaned.add(index)
        }
    }
    return cleaned.toSet()
}
