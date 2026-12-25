package com.jan.quicktra.ui.glass

import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.geometry.Offset
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleStartEffect
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.sin
import kotlinx.coroutines.flow.first

private const val HALF_PI = PI.toFloat() / 2f

// Closer to the target than this it is there. Less than a pixel.
private const val ARRIVED = 0.002f

/** How [TiltingLightEffect] moves the light. */
@Immutable
data class LightTilt(
    /** A quick tilt by this much takes the light all the way out. Smaller is more sensitive. */
    val degreesToEdge: Float = 25f,
    /** How strongly the light is drawn back. At 0.4 it loses a third of its way every second. */
    val drift: Float = 0.4f,
)

/**
 * Lets the user push the light away from its [LightState.target] by tilting the device, towards the
 * side that goes down. It stays in a circle around the target, as wide as the screen.
 *
 * All the time, also during a tilt, the light drifts back to the target. So what counts is how the
 * device is turned, not how it is held: at any angle, the light ends up at the target again.
 */
@Composable
fun TiltingLightEffect(tilt: LightTilt = LightTilt()) {
    val scene = LocalGlassScene.current
    LifecycleStartEffect(tilt, scene) {
        scene.tilts += tilt
        onStopOrDispose { scene.tilts -= tilt }
    }
}

/**
 * Does it for every [TiltingLightEffect] in the scene. There can be two at once, as with a sheet over a
 * screen that has one itself, but there is only one sensor and one light.
 */
@Composable
internal fun TiltedLight(scene: GlassSceneState) {
    val tilt = scene.tilts.lastOrNull() ?: return
    val sensor = LocalTiltSensor.current
    val light = scene.light
    val lifecycleOwner = LocalLifecycleOwner.current

    LaunchedEffect(tilt, sensor, scene, light, lifecycleOwner) {
        lifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
            val push = TiltPush(tilt)
            sensor.start()
            try {
                while (true) {
                    forEachFrame { seconds ->
                        val size = scene.size
                        if (!size.isEmpty()) {
                            // Half the width of the screen, or its height when it is on its side.
                            val away = push.advance(seconds, sensor.speed) * (size.minDimension / 2f)
                            light.nudge = Offset(away.x / size.width, away.y / size.height)
                        }
                        !push.isResting || sensor.speed != Offset.Zero
                    }
                    // Waiting for a frame would draw the screen, so it waits for a tilt instead.
                    snapshotFlow { sensor.speed }.first { it != Offset.Zero }
                }
            } finally {
                sensor.stop()
                light.nudge = Offset.Zero
            }
        }
    }
}

/** Two motions against each other: the tilt pushes outwards, the drift always pulls back. */
internal class TiltPush(private val tilt: LightTilt) {
    // Without the edge. A length of half pi is at the edge.
    private var pushed = Offset.Zero

    /** True once the light has drifted all the way back. */
    val isResting get() = pushed == Offset.Zero

    /** Where the light should be after [seconds] more, 1 being the edge of the circle. */
    fun advance(seconds: Float, speed: Offset): Offset {
        val radiansToEdge = tilt.degreesToEdge * PI.toFloat() / 180f
        pushed += speed * (seconds * HALF_PI / radiansToEdge)
        pushed *= exp(-tilt.drift * seconds)

        val length = pushed.getDistance()
        if (length < ARRIVED && speed == Offset.Zero) pushed = Offset.Zero
        if (pushed == Offset.Zero) return Offset.Zero
        // Pushing on at the edge doesn't add up, so a tilt back works at once.
        if (length > HALF_PI) pushed *= HALF_PI / length
        // Gets harder to push the closer it is to the edge, instead of hitting it.
        return pushed / pushed.getDistance() * sin(pushed.getDistance())
    }
}
