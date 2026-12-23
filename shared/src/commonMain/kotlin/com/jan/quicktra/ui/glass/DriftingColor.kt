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
private const val MAX_STEP_SECONDS = 0.1f

/** The random colors [DriftingColorEffect] takes the light through. */
@Immutable
data class ColorDrift(
    /** Hues it may take, 0..360. */
    val hues: ClosedFloatingPointRange<Float> = 170f..330f,
    val saturation: Float = 0.75f,
    /** Seconds from one random color to the next. Smaller is faster. */
    val secondsPerColor: Float = 5f,
)

/** Keeps the color of the [light] drifting while the screen is visible. Sets nothing else. */
@Composable
fun DriftingColorEffect(light: LightState, drift: ColorDrift = ColorDrift()) {
    val hue = remember(light, drift) { Wander(drift.hues, drift.secondsPerColor, Random.Default) }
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
            var last = TimeSource.Monotonic.markNow()
            while (true) {
                delay(FRAME_MILLIS)
                val now = TimeSource.Monotonic.markNow()
                val seconds = (now - last).toDouble(DurationUnit.SECONDS).toFloat()
                advance(seconds.coerceAtMost(MAX_STEP_SECONDS))
                last = now
            }
        }
    }
}
