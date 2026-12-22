package com.jan.quicktra.ui.glass

import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import kotlin.random.Random
import kotlin.time.DurationUnit
import kotlin.time.TimeSource
import kotlinx.coroutines.delay

// About 30 updates a second. The motion is slow enough not to need more, and it saves battery.
private const val FRAME_MILLIS = 33L
private const val MAX_STEP_SECONDS = 0.1f

/** How [DriftingLightEffect] moves the light through random positions and colors. */
@Immutable
data class LightDrift(
    /** Where the light may go, as fractions of the scene. Null leaves the position to you. */
    val area: Rect? = Rect(left = 0.05f, top = 0.05f, right = 0.95f, bottom = 0.95f),
    /** Hues it may take, 0..360. Null leaves the color to you. */
    val hues: ClosedFloatingPointRange<Float>? = 170f..330f,
    val saturation: Float = 0.75f,
    /** Seconds from one random position to the next. Smaller is faster. */
    val secondsPerMove: Float = 1f,
    /** Seconds from one random color to the next. Smaller is faster. */
    val secondsPerColor: Float = 5f,
)

/**
 * A random generator for a [LightController]: keeps the light drifting while the screen is visible.
 * It only sets what [drift] covers, so the rest, such as the brightness, stays free for you to set.
 */
@Composable
fun DriftingLightEffect(controller: LightController, drift: LightDrift = LightDrift()) {
    val drifter = remember(controller, drift) { LightDrifter(controller, drift) }
    val lifecycleOwner = LocalLifecycleOwner.current

    // Runs before the first draw, so the light is never seen jumping to where the drift starts.
    DisposableEffect(drifter) {
        drifter.advance(0f)
        onDispose {}
    }

    LaunchedEffect(drifter, lifecycleOwner) {
        lifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
            var last = TimeSource.Monotonic.markNow()
            while (true) {
                // A timer instead of withFrameNanos, which would wake up on every display frame.
                delay(FRAME_MILLIS)
                val now = TimeSource.Monotonic.markNow()
                val seconds = (now - last).toDouble(DurationUnit.SECONDS).toFloat()
                drifter.advance(seconds.coerceAtMost(MAX_STEP_SECONDS))
                last = now
            }
        }
    }
}

internal class LightDrifter(
    private val controller: LightController,
    private val drift: LightDrift,
    random: Random = Random.Default,
) {
    private val x = drift.area?.let { Wander(it.left..it.right, drift.secondsPerMove, random) }
    private val y = drift.area?.let { Wander(it.top..it.bottom, drift.secondsPerMove, random) }
    private val hue = drift.hues?.let { Wander(it, drift.secondsPerColor, random) }

    fun advance(seconds: Float) {
        if (x != null && y != null) {
            x.advance(seconds)
            y.advance(seconds)
            controller.jumpTo(Offset(x.value, y.value))
        }
        if (hue != null) {
            hue.advance(seconds)
            controller.color = Color.hsv(hue.value, drift.saturation, 1f)
        }
    }
}
