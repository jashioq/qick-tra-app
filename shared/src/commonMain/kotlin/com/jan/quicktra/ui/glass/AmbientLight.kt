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

// Where the light may go, as fractions of the glass.
private val POSITION_RANGE = 0.05f..0.95f
private const val SATURATION = 0.75f

// Seconds between the random points the light drifts through, at speed 1.
private const val MOVE_SECONDS = 5f
private const val COLOR_SECONDS = 9f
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
) {
    /** Center of the light in pixels on a glass of the given size. */
    fun positionIn(size: Size) = Offset(position.x * size.width, position.y * size.height)
}

/**
 * The moving light. Read it inside a draw block (`drawBehind`, `Canvas`, `graphicsLayer`), so a
 * change only redraws and does not recompose.
 */
@Stable
class AmbientLightState(
    val settings: GlassSettings = GlassSettings(),
    random: Random = Random.Default,
) {
    private val x = Wander(POSITION_RANGE, MOVE_SECONDS, random)
    private val y = Wander(POSITION_RANGE, MOVE_SECONDS, random)
    private val hue = Wander(settings.hue, COLOR_SECONDS, random)
    private val brightness = Wander(settings.brightness, BRIGHTNESS_SECONDS, random)

    var light by mutableStateOf(snapshot())
        private set

    /** Size of the glass in pixels. */
    var glassSize by mutableStateOf(Size.Zero)
        internal set

    /** Where the light is in pixels, from the top left corner of the glass. */
    val positionInPixels: Offset
        get() = light.positionIn(glassSize)

    internal fun advance(seconds: Float) {
        x.advance(seconds * settings.movementSpeed)
        y.advance(seconds * settings.movementSpeed)
        hue.advance(seconds * settings.colorSpeed)
        brightness.advance(seconds * settings.brightnessSpeed)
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
fun rememberAmbientLightState(settings: GlassSettings = GlassSettings()): AmbientLightState {
    val state = remember(settings) { AmbientLightState(settings) }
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
