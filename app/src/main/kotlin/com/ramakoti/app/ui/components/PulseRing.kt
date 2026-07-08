package com.ramakoti.app.ui.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * A gentle, meditative pulse ring rendered behind the live counter.
 *
 * Two concentric rings expand and fade to convey continuous listening —
 * subtle enough not to distract, present enough to reassure. Only shown
 * while [active] is true (i.e. while the session is running).
 */
@Composable
fun PulseRing(
    active: Boolean,
    modifier: Modifier = Modifier,
    size: Dp = 220.dp,
    color: Color = MaterialTheme.colorScheme.primary
) {
    val transition = rememberInfiniteTransition(label = "pulse")
    val progress1 by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(2400, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "p1"
    )
    val progress2 by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(2400, delayMillis = 1200, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "p2"
    )

    Canvas(modifier = modifier.size(size)) {
        if (!active) return@Canvas
        val center = Offset(this.size.width / 2f, this.size.height / 2f)
        val maxRadius = this.size.minDimension / 2f

        fun drawWave(progress: Float) {
            val radius = maxRadius * (0.35f + 0.65f * progress)
            val alpha = (1f - progress).coerceIn(0f, 1f) * 0.35f
            drawCircle(
                color = color.copy(alpha = alpha),
                radius = radius,
                center = center,
                style = androidx.compose.ui.graphics.drawscope.Stroke(
                    width = 2f + 4f * (1f - progress)
                )
            )
        }
        drawWave(progress1)
        drawWave(progress2)
    }
}
