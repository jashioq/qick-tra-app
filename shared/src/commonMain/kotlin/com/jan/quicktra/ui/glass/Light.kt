package com.jan.quicktra.ui.glass

import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

private val DEFAULT_POSITION = Offset(0.5f, 0.5f)
private val DEFAULT_COLOR = Color.hsv(hue = 220f, saturation = 0.08f, value = 0.8f)
private val DEFAULT_RADIUS = 500.dp
private val DEFAULT_DEPTH = 100.dp

/**
 * The light behind the frosted sheet. Set any property at any time, from an effect, an animation or
 * a callback. Everything in the [GlassScene] follows.
 *
 * The glass reads it only while drawing, so changing it redraws and never recomposes.
 */
@Stable
class LightState(
    position: Offset = DEFAULT_POSITION,
    color: Color = DEFAULT_COLOR,
    brightness: Float = 1f,
    radius: Dp = DEFAULT_RADIUS,
    depth: Dp = DEFAULT_DEPTH,
) {
    /** Fraction of the scene, from the top left corner. Outside 0..1 the light is off screen. */
    var position by mutableStateOf(position)

    var color by mutableStateOf(color)

    /** 0 is off, 1 is normal. Above 1 the sheet still gets brighter, but plates do not react more. */
    var brightness by mutableStateOf(brightness)

    /** How far the light reaches from its center. */
    var radius by mutableStateOf(radius)

    /** How far behind the sheet it sits. Further away, reflections turn more gently as it moves. */
    var depth by mutableStateOf(depth)

    /**
     * Where the light should go and stay, as a fraction of the scene. Null lets it go back to its
     * path. [OrbitingLightEffect] takes it there. Without that it does nothing.
     */
    var target: Offset? by mutableStateOf(null)

    /**
     * How far from its [target] the light should be, as a fraction of the scene. The light follows it
     * just as softly as the target. [TiltingLightEffect] sets it on every frame.
     */
    var nudge by mutableStateOf(Offset.Zero)

    /**
     * True while the user waits for something. [OrbitingLightEffect] then keeps the light in
     * the center of the scene, and [FlashingLightEffect] flashes it in bright colors. It goes before a [target].
     */
    var isLoading by mutableStateOf(false)

    private val holders = mutableListOf<Holder>()

    /** Takes the light to [target] until [letGo]. Whoever held it before gets it back then. */
    internal fun hold(target: Offset): Holder {
        val holder = Holder(target)
        holders += holder
        this.target = target
        return holder
    }

    internal fun letGo(holder: Holder) {
        val hadIt = holders.lastOrNull() === holder
        holders -= holder
        if (hadIt) target = holders.lastOrNull()?.target
    }

    internal class Holder(val target: Offset)

    /** True while it is on its way to somewhere, so faster than usual. */
    internal var isGliding by mutableStateOf(false)
}

/** Remembers a light that starts with these values. Change it through the returned state. */
@Composable
fun rememberLightState(
    position: Offset = DEFAULT_POSITION,
    color: Color = DEFAULT_COLOR,
    brightness: Float = 1f,
    radius: Dp = DEFAULT_RADIUS,
    depth: Dp = DEFAULT_DEPTH,
): LightState = remember { LightState(position, color, brightness, radius, depth) }
