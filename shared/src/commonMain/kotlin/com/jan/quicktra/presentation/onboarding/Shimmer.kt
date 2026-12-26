package com.jan.quicktra.presentation.onboarding

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.EaseInOutSine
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
import androidx.compose.ui.unit.dp
import androidx.compose.ui.util.lerp
import kotlinx.coroutines.delay

private const val FIRST_PAUSE_MILLIS = 700L
private const val PAUSE_MILLIS = 3_200L
private const val PASS_MILLIS = 2_300

private val BAND_WIDTH = 190.dp

/** How much further right the band is at the top, as a share of the height. */
private const val SLANT = 0.45f

// White can't get any brighter, so the band has the color of the light, and is white-hot in the middle.
private val AMBER = Color(0xFFFFB56B)
private val BAND = arrayOf(
    0f to AMBER.copy(alpha = 0f),
    0.3f to AMBER.copy(alpha = 0.85f),
    0.5f to Color(0xFFFFF6E8),
    0.7f to AMBER.copy(alpha = 0.85f),
    1f to AMBER.copy(alpha = 0f),
)

/** While [isOn], a band of light passes over the content from time to time. Only what is drawn catches it. */
internal fun Modifier.shimmer(isOn: Boolean): Modifier = composed {
    val passed = remember { Animatable(0f) }
    LaunchedEffect(isOn) {
        passed.snapTo(0f)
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
            drawRect(Brush.linearGradient(*BAND, start = start, end = end), blendMode = BlendMode.SrcAtop)
        }
}
