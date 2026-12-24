package com.jan.quicktra.ui.glass

import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.geometry.center
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import kotlin.math.PI
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.sin

private const val MAX_STEP_SECONDS = 0.1f

/** The path [OrbitingLightEffect] moves the light on: around the scene, along its edges. */
@Immutable
data class LightOrbit(
    /** How far inside the edges of the scene the path runs, as a share of the scene's width. */
    val inset: Float = 0.1f,
    /**
     * Radius of the path's corners. The default is much rounder than the corners of an iPhone, but
     * leaves a straight part between them. At half the width of the path they would meet.
     */
    val cornerRadius: Dp = 110.dp,
    /** Seconds for one round. Smaller is faster. */
    val secondsPerRound: Float = 10f,
    /**
     * How eagerly the light goes to a [LightState.target] and back. Its speed is in proportion
     * to how far it still has to go. At 4 it needs a bit over a second, at 8 half of that.
     */
    val eagerness: Float = 4f,
    /** Diameter of the circle it runs in while [LightState.isLoading], as a share of the width. */
    val loadingWidth: Float = 1f,
    /** Seconds for one round of that circle at full speed. */
    val loadingSecondsPerRound: Float = 1.8f,
    /** How quickly it gets to full speed. At 5 it is almost there after 0.6 seconds. */
    val loadingSpeedUp: Float = 5f,
)

/**
 * Keeps the [light] going around the [GlassScene] this is in while the screen is visible. When it
 * gets a [LightState.target], it glides there and stays. Once that is null again, it glides back to
 * the path, which has moved on meanwhile. While [LightState.isLoading], it runs in a circle instead.
 *
 * It sets the position on every frame, so nothing else can.
 */
@Composable
fun OrbitingLightEffect(light: LightState, orbit: LightOrbit = LightOrbit()) {
    val scene = LocalGlassScene.current
    val density = LocalDensity.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val orbiter = remember(light, orbit) { LightOrbiter(light, orbit) }

    LaunchedEffect(orbiter, scene, density, lifecycleOwner) {
        lifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
            var last = withFrameNanos { it }
            while (true) {
                withFrameNanos { now ->
                    val seconds = (now - last) / 1_000_000_000f
                    orbiter.advance(seconds.coerceAtMost(MAX_STEP_SECONDS), scene.size, density)
                    last = now
                }
            }
        }
    }
}

/**
 * The light follows the path, a target or the loading circle. What eases is only how far it is from that, so it
 * stays exactly on the path, corners included, once it is there.
 */
internal class LightOrbiter(
    private val light: LightState,
    private val orbit: LightOrbit,
) {
    private var round = 0f

    // What the light follows, in pixels. Null before the first step.
    private var followed: Offset? = null
    private var followedVelocity = Offset.Zero
    private var target: Offset? = null
    private var isLoading = false

    // On the loading circle, in radians, and rounds per second.
    private var angle = 0f
    private var loadingSpeed = 0f

    // The light as seen from there.
    private var distance = Offset.Zero
    private var velocity = Offset.Zero

    fun advance(seconds: Float, scene: Size, density: Density) {
        if (seconds <= 0f || scene.isEmpty()) return

        val path = Rect(Offset.Zero, scene)
            .deflate((orbit.inset * scene.width).coerceAtMost(scene.minDimension / 2f))
        val radius = with(density) { orbit.cornerRadius.toPx() }
        val start = pointOnRoundedRect(path, radius, round)
        round = (round + seconds / orbit.secondsPerRound) % 1f
        val end = pointOnRoundedRect(path, radius, round)

        val newTarget = light.target
        val startsLoading = light.isLoading && !isLoading
        val changed = newTarget != target || light.isLoading != isLoading
        val before: Offset
        val after: Offset
        if (light.isLoading) {
            if (startsLoading) {
                // From the nearest point of the circle, at rest.
                val fromCenter = light.position * scene - scene.center
                angle = atan2(fromCenter.y, fromCenter.x)
                loadingSpeed = 0f
            }
            before = pointOnCircle(scene)
            val fullSpeed = 1f / orbit.loadingSecondsPerRound
            loadingSpeed = approach(loadingSpeed, fullSpeed, orbit.loadingSpeedUp, seconds)
            angle = (angle + 2f * PI.toFloat() * loadingSpeed * seconds) % (2f * PI.toFloat())
            after = pointOnCircle(scene)
        } else {
            before = newTarget?.times(scene) ?: start
            after = newTarget?.times(scene) ?: end
        }
        val pace = (after - before) / seconds

        // Something else to follow: where the light is and how fast it goes stays the same.
        val old = followed
        if (old == null) {
            distance = light.position * scene - before
            velocity = -pace
        } else if (changed) {
            distance += old - before
            velocity += followedVelocity - pace
        }
        target = newTarget
        isLoading = light.isLoading

        // A spring without bounce, solved exactly, so that the frame rate makes no difference.
        val push = velocity + distance * orbit.eagerness
        val fade = exp(-orbit.eagerness * seconds)
        distance = (distance + push * seconds) * fade
        velocity = (velocity - push * (orbit.eagerness * seconds)) * fade

        followed = after
        followedVelocity = pace
        val position = after + distance
        light.position = Offset(position.x / scene.width, position.y / scene.height)
    }

    private fun pointOnCircle(scene: Size): Offset =
        scene.center + Offset(cos(angle), sin(angle)) * (scene.width * orbit.loadingWidth / 2f)
}

/** Takes [value] closer to [goal], slower the closer it is. Doesn't depend on the frame rate. */
internal fun approach(value: Float, goal: Float, rate: Float, seconds: Float): Float =
    goal + (value - goal) * exp(-rate * seconds)

private operator fun Offset.times(size: Size) = Offset(x * size.width, y * size.height)

/**
 * The point at [share], 0 to 1, of the way around [rect] with rounded corners. Clockwise from the
 * left end of the top side, at an even speed.
 */
internal fun pointOnRoundedRect(rect: Rect, cornerRadius: Float, share: Float): Offset {
    val radius = cornerRadius.coerceAtMost(rect.minDimension / 2f)
    val width = rect.width - 2 * radius
    val height = rect.height - 2 * radius
    val corner = PI.toFloat() / 2f * radius
    var left = share * 2 * (width + height + 2 * corner)

    var point = rect.topLeft + Offset(radius, 0f)
    var ahead = Offset(1f, 0f)
    // Each side together with the corner that follows it.
    for (side in 0..3) {
        val inwards = Offset(-ahead.y, ahead.x)
        val length = if (side % 2 == 0) width else height
        if (left <= length) return point + ahead * left
        left -= length
        point += ahead * length
        if (left <= corner) {
            val angle = left / radius
            return point + ahead * (radius * sin(angle)) + inwards * (radius * (1 - cos(angle)))
        }
        left -= corner
        point += (ahead + inwards) * radius
        ahead = inwards
    }
    // Only float rounding gets here: all the way around.
    return point
}
