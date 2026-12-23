package com.jan.quicktra.ui.glass

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.VectorConverter
import androidx.compose.animation.core.spring
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp

// Closer than this to the target, as a fraction of the scene, it has arrived. Under half a pixel.
private val ARRIVED = Offset(0.0002f, 0.0002f)

/** The controller of the [GlassScene]'s light, for screens that move it. */
val LocalLightController = staticCompositionLocalOf<LightController> {
    error("No LightController was provided")
}

/**
 * Controls a [LightState]: moves it smoothly or at once, and sets how it looks. It decides nothing
 * itself. Something else does, such as [OrbitingLightEffect] or [DriftingLightEffect].
 *
 * @param stiffness how quickly [moveTo] gets there, unless it is told otherwise. Higher is quicker.
 */
@Stable
class LightController(
    private val light: LightState,
    private val stiffness: Float = Spring.StiffnessVeryLow,
) {
    private val motion = Animatable(light.position, Offset.VectorConverter)

    /** Where the light is now, see [LightState.position]. */
    val position: Offset get() = light.position

    /**
     * Where the [OrbitingLightEffect] should take the light, a fraction of the scene. Null lets it
     * go back to its path. Does nothing without that effect.
     */
    var target: Offset? by mutableStateOf(null)

    var color: Color by light::color
    var brightness: Float by light::brightness
    var radius: Dp by light::radius
    var depth: Dp by light::depth

    /** Puts the light at [position] at once. A [moveTo] in progress stops. */
    fun jumpTo(position: Offset) {
        light.position = position
    }

    /**
     * Glides to [target], a fraction of the scene. It speeds up, then eases to a stop, and the
     * further it has to go, the faster it moves. A new call takes over without losing speed.
     * If something else moves the light meanwhile, the glide leaves it there.
     */
    suspend fun moveTo(target: Offset, stiffness: Float = this.stiffness) {
        // The light was moved without us: start from where it is now, at rest.
        if (motion.value != light.position) motion.snapTo(light.position)
        var written = light.position
        // A spring without bounce: its speed grows with the distance.
        motion.animateTo(target, spring(Spring.DampingRatioNoBouncy, stiffness, ARRIVED)) {
            // Once something else has moved the light, this never matches again.
            if (light.position == written) {
                light.position = value
                written = value
            }
        }
    }
}
