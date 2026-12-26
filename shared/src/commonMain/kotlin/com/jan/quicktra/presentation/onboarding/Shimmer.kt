package com.jan.quicktra.presentation.onboarding

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.EaseInOutSine
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.unit.dp
import androidx.compose.ui.util.lerp
import com.jan.quicktra.ui.glass.LocalGlassScene
import kotlin.math.pow
import kotlinx.coroutines.delay

private const val FIRST_PAUSE_MILLIS = 700L
private const val PAUSE_MILLIS = 3_200L
private const val PASS_MILLIS = 2_300

private val BAND_WIDTH = 190.dp

/** How much further right the band is at the top, as a share of the height. */
private const val SLANT = 0.45f

private const val BAND_ALPHA = 0.85f

/** White has 1, and what shimmers is white. So the band can't be brighter than that, only darker. */
private const val MAX_LUMINANCE = 0.42f

/**
 * The color of a band of light on something white: that of the [light], but dark enough to be seen on it.
 * That matters when the light is almost white itself.
 */
internal fun shimmerColor(light: Color): Color {
    val luminance = light.luminance()
    if (luminance <= MAX_LUMINANCE) return light
    // Luminance is linear, and the color is not.
    val share = (MAX_LUMINANCE / luminance).pow(1f / GAMMA)
    return Color(light.red * share, light.green * share, light.blue * share)
}

private const val GAMMA = 2.2f

/** White-hot in the middle. */
private fun band(color: Color, start: Offset, end: Offset): Brush {
    val edge = color.copy(alpha = BAND_ALPHA)
    val outside = color.copy(alpha = 0f)
    return Brush.linearGradient(
        0f to outside,
        0.3f to edge,
        0.5f to lerp(color, Color.White, 0.92f),
        0.7f to edge,
        1f to outside,
        start = start,
        end = end,
    )
}

/**
 * While [isOn], a band of light passes over the content from time to time. Only what is drawn catches it.
 * It has the color of the light of the scene. One that is on its way still goes to the end when it is
 * turned off.
 */
internal fun Modifier.shimmer(isOn: Boolean): Modifier = composed {
    val scene = LocalGlassScene.current
    val passed = remember { Animatable(0f) }
    LaunchedEffect(isOn) {
        if (passed.value > 0f) {
            passed.animateTo(1f, tween(((1f - passed.value) * PASS_MILLIS).toInt(), easing = LinearEasing))
            passed.snapTo(0f)
        }
        if (!isOn) return@LaunchedEffect
        delay(FIRST_PAUSE_MILLIS)
        while (true) {
            passed.animateTo(1f, tween(PASS_MILLIS, easing = EaseInOutSine))
            passed.snapTo(0f)
            delay(PAUSE_MILLIS)
        }
    }
    this
        .graphicsLayer {
            val isPassing = passed.value > 0f && passed.value < 1f
            compositingStrategy = if (isPassing) CompositingStrategy.Offscreen else CompositingStrategy.Auto
        }
        .drawWithContent {
            drawContent()
            val progress = passed.value
            if (progress <= 0f || progress >= 1f) return@drawWithContent
            val band = BAND_WIDTH.toPx()
            val slant = size.height * SLANT
            // From where nothing of it can be seen to where nothing of it can be seen.
            val left = lerp(-band - slant, size.width + slant, progress)
            val start = Offset(left, 0f)
            // At a right angle to the edge of the band.
            val end = start + Offset(band, band * SLANT)
            drawRect(band(shimmerColor(scene.light.color), start, end), blendMode = BlendMode.SrcAtop)
        }
}
