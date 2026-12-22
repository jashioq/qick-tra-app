package com.jan.quicktra.ui.glass

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import kotlin.math.exp

private const val PEAK_ALPHA = 0.9f

// Distance to amount of glow, along a bell curve from 1 at the center to 0 at the edge.
// With only a few gradient stops, each one would show up as a ring.
private val FALLOFF: List<Pair<Float, Float>> = List(17) { index ->
    val distance = index / 16f
    val edge = exp(-4f)
    distance to (exp(-4f * distance * distance) - edge) / (1f - edge)
}

/**
 * Draws the soft light. [brightness] mostly changes the center and leaves the faint outer part
 * alone, so a dimmer light does not look smaller.
 */
internal fun DrawScope.drawGlow(center: Offset, radius: Float, color: Color, brightness: Float) {
    val level = brightness.coerceIn(0.01f, 1f)
    val stops = Array(FALLOFF.size) { index ->
        val (distance, amount) = FALLOFF[index]
        val alpha = PEAK_ALPHA * level * amount / (level + amount * (1f - level))
        // Whiter towards the center.
        val white = 0.25f * amount * amount
        distance to Color(
            red = color.red + (1f - color.red) * white,
            green = color.green + (1f - color.green) * white,
            blue = color.blue + (1f - color.blue) * white,
            alpha = alpha,
        )
    }
    drawRect(Brush.radialGradient(*stops, center = center, radius = radius))
}
