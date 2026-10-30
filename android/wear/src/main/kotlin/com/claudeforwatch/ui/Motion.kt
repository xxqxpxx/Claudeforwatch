package com.claudeforwatch.ui

import android.provider.Settings
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.StartOffset
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.wear.compose.material3.MaterialTheme

/**
 * True when the user turned animations off (Developer options or Accessibility "Remove
 * animations"). Looping and decorative motion is skipped then; it also saves power.
 */
@Composable
fun rememberReduceMotion(): Boolean {
    val resolver = LocalContext.current.contentResolver
    return remember(resolver) {
        runCatching { Settings.Global.getFloat(resolver, Settings.Global.ANIMATOR_DURATION_SCALE, 1f) }
            .getOrDefault(1f) == 0f
    }
}

/**
 * "Claude is typing" bubble shown until the first words of a reply arrive. Three dots pulse
 * in turn; with reduced motion they are drawn still. Cheap: one infinite transition, alpha
 * and scale only (no relayout).
 */
@Composable
fun TypingIndicator(modifier: Modifier = Modifier) {
    val colors = MaterialTheme.colorScheme
    val reduce = rememberReduceMotion()
    Row(modifier.fillMaxWidth().padding(vertical = 2.dp).semantics { contentDescription = "Claude is replying" }) {
        Row(
            Modifier
                .background(colors.surfaceContainer, RoundedCornerShape(18.dp))
                .padding(horizontal = 14.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            if (reduce) {
                repeat(3) { Dot(alpha = 0.7f, scale = 1f) }
            } else {
                val transition = rememberInfiniteTransition(label = "typing")
                repeat(3) { i ->
                    val phase by transition.animateFloat(
                        initialValue = 0f,
                        targetValue = 1f,
                        animationSpec = infiniteRepeatable(
                            animation = tween(durationMillis = 600, easing = FastOutSlowInEasing),
                            repeatMode = RepeatMode.Reverse,
                            initialStartOffset = StartOffset(i * 180),
                        ),
                        label = "dot$i",
                    )
                    Dot(alpha = 0.35f + 0.65f * phase, scale = 0.8f + 0.2f * phase)
                }
            }
        }
    }
}

@Composable
private fun Dot(alpha: Float, scale: Float) {
    Box(
        Modifier
            .size(7.dp)
            .graphicsLayer { this.alpha = alpha; scaleX = scale; scaleY = scale }
            .background(MaterialTheme.colorScheme.onSurfaceVariant, CircleShape),
    )
}
