package com.jan.quicktra.ui.glass

import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import kotlin.random.Random
import kotlin.time.DurationUnit
import kotlin.time.TimeSource
import kotlinx.coroutines.delay

// How far the light may go. Position is a fraction of the glass: 0 is left/top, 1 is right/bottom.
private val HORIZONTAL_RANGE = 0.05f..0.95f
private val VERTICAL_RANGE = 0.05f..0.95f
private val HUE_RANGE = 170f..330f // teal, blue, violet, pink
private val BRIGHTNESS_RANGE = 0.45f..1f
private const val SATURATION = 0.75f

// How slowly it changes: seconds between random points. Bigger is calmer.
private const val MOVE_SECONDS = 5f
private const val HUE_SECONDS = 9f
private const val BRIGHTNESS_SECONDS = 4f

// About 30 updates a second. The motion is slow enough not to need more, and it saves battery.
private const val FRAME_MILLIS = 33L
private const val MAX_STEP_SECONDS = 0.1f

/** The light behind the glass at one instant. */
@Immutable
data class AmbientLight(
    /** Fraction of the glass, from the top left corner. */
    val position: Offset,
    val color: Color,
    /** 0 is off, 1 is full. */
    val brightness: Float,
)

/**
 * The moving light. Read it inside a draw block (`drawBehind`, `Canvas`, `graphicsLayer`), so a
 * change only redraws and does not recompose.
 */
@Stable
class AmbientLightState(random: Random = Random.Default) {
    private val x = Wander(HORIZONTAL_RANGE, MOVE_SECONDS, random)
    private val y = Wander(VERTICAL_RANGE, MOVE_SECONDS, random)
    private val hue = Wander(HUE_RANGE, HUE_SECONDS, random)
    private val brightness = Wander(BRIGHTNESS_RANGE, BRIGHTNESS_SECONDS, random)

    var light by mutableStateOf(snapshot())
        private set

    /** Size of the glass in pixels. */
    var glassSize by mutableStateOf(Size.Zero)
        internal set

    /** Where the light is in pixels, from the top left corner of the glass. */
    val positionInPixels: Offset
        get() = Offset(light.position.x * glassSize.width, light.position.y * glassSize.height)

    internal fun advance(seconds: Float) {
        x.advance(seconds)
        y.advance(seconds)
        hue.advance(seconds)
        brightness.advance(seconds)
        light = snapshot()
    }

    private fun snapshot() = AmbientLight(
        position = Offset(x.value, y.value),
        color = Color.hsv(hue.value, SATURATION, 1f),
        brightness = brightness.value,
    )
}

/** Creates the light and keeps it moving while the screen is visible. */
@Composable
fun rememberAmbientLightState(): AmbientLightState {
    val state = remember { AmbientLightState() }
    val lifecycleOwner = LocalLifecycleOwner.current

    LaunchedEffect(state, lifecycleOwner) {
        lifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
            var last = TimeSource.Monotonic.markNow()
            while (true) {
                // A timer instead of withFrameNanos, which would wake up on every display frame.
                delay(FRAME_MILLIS)
                val now = TimeSource.Monotonic.markNow()
                val seconds = (now - last).toDouble(DurationUnit.SECONDS).toFloat()
                state.advance(seconds.coerceAtMost(MAX_STEP_SECONDS))
                last = now
            }
        }
    }
    return state
}
