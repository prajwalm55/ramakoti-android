package com.ramakoti.app.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import com.ramakoti.app.core.util.CountFormatter

/**
 * Big animated numeric counter. Each digit slides upward on increment, giving a
 * pleasing "flipboard" feel without being distracting.
 */
@Composable
fun AnimatedCounter(
    value: Int,
    modifier: Modifier = Modifier,
    style: TextStyle = MaterialTheme.typography.displayLarge,
    color: Color = MaterialTheme.colorScheme.primary
) {
    val formatted = CountFormatter.format(value)
    AnimatedContent(
        targetState = formatted,
        transitionSpec = {
            (slideInVertically(animationSpec = tween(220)) { it / 2 } + fadeIn())
                .togetherWith(slideOutVertically(animationSpec = tween(220)) { -it / 2 } + fadeOut())
        },
        label = "animated-counter",
        modifier = modifier
    ) { text ->
        Text(text = text, style = style, color = color)
    }
}
