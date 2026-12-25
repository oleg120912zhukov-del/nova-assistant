package app.nova.ui.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlin.math.sin

/**
 * Брендовый орб Nova: liquid-glass droplet + soft eye-slits.
 * [active] усиливает пульсацию (Live / listening).
 */
@Composable
fun NovaOrb(
    modifier: Modifier = Modifier,
    size: Dp = 120.dp,
    active: Boolean = false
) {
    val transition = rememberInfiniteTransition(label = "orb")
    val pulse by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(if (active) 1200 else 2800, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "pulse"
    )
    val spin by transition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(12000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "spin"
    )

    val cyan = Color(0xFF7AD7FF)
    val violet = Color(0xFF6E63FF)
    val ink = Color(0xFF1B2430)

    Canvas(modifier = modifier.size(size)) {
        val r = this.size.minDimension / 2f
        val c = Offset(this.size.width / 2f, this.size.height / 2f)
        val scale = 0.92f + 0.08f * pulse * if (active) 1.4f else 1f

        // Outer glow
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(
                    cyan.copy(alpha = 0.25f + 0.2f * pulse),
                    violet.copy(alpha = 0.12f),
                    Color.Transparent
                ),
                center = c,
                radius = r * 1.15f
            ),
            radius = r * 1.1f,
            center = c
        )

        // Core orb
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(
                    cyan.copy(alpha = 0.95f),
                    violet.copy(alpha = 0.85f),
                    ink.copy(alpha = 0.9f)
                ),
                center = Offset(
                    c.x + r * 0.15f * sin(Math.toRadians(spin.toDouble()).toFloat()),
                    c.y - r * 0.1f
                ),
                radius = r * scale
            ),
            radius = r * 0.78f * scale,
            center = c
        )

        // Eye slits
        val eyeY = c.y - r * 0.05f
        val eyeW = r * 0.14f
        val eyeH = r * 0.035f
        val gap = r * 0.22f
        drawRoundRect(
            color = ink.copy(alpha = 0.85f),
            topLeft = Offset(c.x - gap - eyeW, eyeY - eyeH / 2),
            size = androidx.compose.ui.geometry.Size(eyeW * 2, eyeH * 2),
            cornerRadius = androidx.compose.ui.geometry.CornerRadius(eyeH, eyeH)
        )
        drawRoundRect(
            color = ink.copy(alpha = 0.85f),
            topLeft = Offset(c.x + gap - eyeW, eyeY - eyeH / 2),
            size = androidx.compose.ui.geometry.Size(eyeW * 2, eyeH * 2),
            cornerRadius = androidx.compose.ui.geometry.CornerRadius(eyeH, eyeH)
        )
    }
}
