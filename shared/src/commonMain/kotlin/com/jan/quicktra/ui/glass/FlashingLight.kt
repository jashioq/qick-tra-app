package com.jan.quicktra.ui.glass

import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.lerp
import androidx.compose.ui.util.lerp
import kotlin.math.floor
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.onEach

private const val MAX_STEP_SECONDS = 0.1f

/** How [FlashingLightEffect] flashes. The first flash is number 0. */
@Immutable
data class LightFlashes(
    /**
     * One per flash, over and over: purple, orange, blue, pink and green. Each looks equally
     * different from the one before it, the first from the last too: 0.38 apart in Oklab. They jump
     * across the color wheel, because neighbors on it would differ less. To change one, the others
     * have to move too.
     */
    val colors: List<Color> = listOf(
        Color(0xFFAB4AFE),
        Color(0xFFEE9209),
        Color(0xFF0478E5),
        Color(0xFFFE095D),
        Color(0xFF08AA6F),
    ),
    /**
     * From one flash to the next. Keep it above a third of a second: more than three flashes in a
     * second can trigger seizures in people with photosensitive epilepsy.
     */
    val secondsPerFlash: Float = 0.5f,
    /** The part of a flash in which it gets brighter and changes its color. Then it only dims. */
    val rise: Float = 0.25f,
    /** At the peak of a flash. Between flashes the light is as bright and wide as normal. */
    val brightness: Float = 2f,
    val radius: Dp = 675.dp,
    /** How long the last color takes to go back to the normal one. */
    val fadeSeconds: Float = 0.6f,
) {
    /** How far the light is from normal, 0, to the peak, 1. At 2.5 the third flash is half over. */
    fun strengthAt(flash: Float): Float {
        val share = flash - floor(flash)
        return if (share < rise) ease(share / rise) else ease((1f - share) / (1f - rise))
    }

    /**
     * The color at the same moment. The first flash comes out of the [normal] color. It is done
     * halfway up to the peak: between two colors the light is pale, which would show if it were bright.
     */
    fun colorAt(flash: Float, normal: Color): Color {
        val index = floor(flash).toInt()
        val before = if (index == 0) normal else colors[(index - 1) % colors.size]
        val share = ((flash - index) / (rise / 2f)).coerceAtMost(1f)
        return lerp(before, colors[index % colors.size], ease(share))
    }
}

/**
 * Gives the [light] its [normalColor], which can change at any time. While [LightState.isLoading],
 * it flashes in the colors of [flashes], and every flash starts and ends at the brightness and
 * radius the light had before. The last flash always finishes.
 *
 * Put it where the light is created, not on a screen, so that the light also goes back to normal
 * when the screen that asked for it goes away.
 */
@Composable
fun FlashingLightEffect(
    light: LightState,
    normalColor: Color,
    flashes: LightFlashes = LightFlashes(),
) {
    val normal by rememberUpdatedState(normalColor)
    val normalBrightness = remember(light) { light.brightness }
    val normalRadius = remember(light) { light.radius }

    LaunchedEffect(light, flashes) {
        while (true) {
            snapshotFlow { light.isLoading to normal }
                .onEach { (_, color) -> light.color = color }
                .first { (isLoading, _) -> isLoading }

            var flash = 0f
            var faded = 0f
            var last = withFrameNanos { it }
            while (light.isLoading || faded < 1f) {
                withFrameNanos { now ->
                    val seconds = ((now - last) / 1_000_000_000f).coerceAtMost(MAX_STEP_SECONDS)
                    last = now
                    val next = flash + seconds / flashes.secondsPerFlash
                    // No new flash once the loading is over.
                    val end = if (flash == floor(flash) && flash > 0f) flash else floor(flash) + 1f
                    flash = if (light.isLoading) next else next.coerceAtMost(end)
                    val fade = seconds / flashes.fadeSeconds
                    faded = (if (light.isLoading) faded - fade else faded + fade).coerceIn(0f, 1f)

                    val strength = flashes.strengthAt(flash)
                    light.brightness = lerp(normalBrightness, flashes.brightness, strength)
                    light.radius = lerp(normalRadius, flashes.radius, strength)
                    light.color = lerp(flashes.colorAt(flash, normal), normal, ease(faded))
                }
            }
        }
    }
}

/** Starts and ends slowly. */
private fun ease(share: Float): Float = share * share * (3f - 2f * share)
