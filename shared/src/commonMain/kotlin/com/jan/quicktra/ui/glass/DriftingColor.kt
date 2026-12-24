package com.jan.quicktra.ui.glass

import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.Color
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import kotlin.random.Random
import kotlin.time.DurationUnit
import kotlin.time.TimeSource
import kotlinx.coroutines.delay

// About 30 updates a second. The color changes slowly enough not to need more.
private const val FRAME_MILLIS = 33L

// Except while loading, when it would be seen changing in steps.
private const val LOADING_FRAME_MILLIS = 16L
private const val MAX_STEP_SECONDS = 0.1f

/** The random colors [DriftingColorEffect] takes the light through. */
@Immutable
data class ColorDrift(
    /**
     * How far apart on the color wheel two colors in a row are, in degrees. All hues are possible.
     * Larger steps give more variety, but also a faster change.
     */
    val hueSteps: ClosedFloatingPointRange<Float> = 50f..130f,
    val saturation: Float = 1f,
    /** Seconds from one random color to the next. Smaller is faster. */
    val secondsPerColor: Float = 6.5f,
    /** The same while [LightState.isLoading]. */
    val loadingSecondsPerColor: Float = 0.5f,
)

// How quickly the drift gets faster and slower. At 5 it is almost there after 0.6 seconds.
private const val SPEED_CHANGE = 5f

/** Keeps the color of the [light] drifting while the screen is visible. Sets nothing else. */
@Composable
fun DriftingColorEffect(light: LightState, drift: ColorDrift = ColorDrift()) {
    val hue = remember(light, drift) { HueWander(drift.hueSteps, drift.secondsPerColor, Random.Default) }
    val lifecycleOwner = LocalLifecycleOwner.current

    fun advance(seconds: Float) {
        hue.advance(seconds)
        light.color = Color.hsv(hue.value, drift.saturation, 1f)
    }

    // Runs before the first draw, so the color is never seen jumping to where the drift starts.
    DisposableEffect(hue) {
        advance(0f)
        onDispose {}
    }

    LaunchedEffect(hue, lifecycleOwner) {
        lifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
            var speed = 1f
            var last = TimeSource.Monotonic.markNow()
            while (true) {
                delay(if (light.isLoading) LOADING_FRAME_MILLIS else FRAME_MILLIS)
                val now = TimeSource.Monotonic.markNow()
                val seconds = (now - last).toDouble(DurationUnit.SECONDS).toFloat()
                    .coerceAtMost(MAX_STEP_SECONDS)
                val fullSpeed =
                    if (light.isLoading) drift.secondsPerColor / drift.loadingSecondsPerColor else 1f
                speed = approach(speed, fullSpeed, SPEED_CHANGE, seconds)
                advance(seconds * speed)
                last = now
            }
        }
    }
}
