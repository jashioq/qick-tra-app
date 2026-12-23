package com.jan.quicktra.ui.glass

import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.sin

private const val MAX_STEP_SECONDS = 0.1f

/** The path [OrbitingLightEffect] moves the light on: around the scene, along its edges. */
@Immutable
data class LightOrbit(
    /** How far inside the edges of the scene the path runs. */
    val inset: Dp = 16.dp,
    /** Radius of the path's corners. The default runs parallel to the corners of a recent iPhone. */
    val cornerRadius: Dp = 46.dp,
    /** Seconds for one round. Smaller is faster. */
    val secondsPerRound: Float = 20f,
    /**
     * How eagerly the light goes to a [LightController.target] and back. Its speed is in proportion
     * to how far it still has to go. At 4 it needs a bit over a second, at 8 half of that.
     */
    val eagerness: Float = 4f,
)

/**
 * Keeps the light of the [GlassScene] this is in going around while the screen is visible. When
 * [controller] gets a [LightController.target], the light glides there and stays. Once that is null
 * again, it glides back to the path, which has moved on meanwhile.
 */
@Composable
fun OrbitingLightEffect(controller: LightController, orbit: LightOrbit = LightOrbit()) {
    val scene = LocalGlassScene.current
    val density = LocalDensity.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val orbiter = remember(controller, orbit) { LightOrbiter(controller, orbit) }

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
 * The light follows either the path or a target. What eases is only how far it is from that, so it
 * stays exactly on the path, corners included, once it is there.
 */
internal class LightOrbiter(
    private val controller: LightController,
    private val orbit: LightOrbit,
) {
    private var round = 0f

    // What the light follows, in pixels. Null before the first step.
    private var followed: Offset? = null
    private var followedVelocity = Offset.Zero
    private var target: Offset? = null

    // The light as seen from there.
    private var distance = Offset.Zero
    private var velocity = Offset.Zero

    fun advance(seconds: Float, scene: Size, density: Density) {
        if (seconds <= 0f || scene.isEmpty()) return

        val path = Rect(Offset.Zero, scene)
            .deflate(with(density) { orbit.inset.toPx() }.coerceAtMost(scene.minDimension / 2f))
        val radius = with(density) { orbit.cornerRadius.toPx() }
        val start = pointOnRoundedRect(path, radius, round)
        round = (round + seconds / orbit.secondsPerRound) % 1f
        val end = pointOnRoundedRect(path, radius, round)

        val newTarget = controller.target
        val before = newTarget?.times(scene) ?: start
        val after = newTarget?.times(scene) ?: end
        val pace = (after - before) / seconds

        // Something else to follow: where the light is and how fast it goes stays the same.
        val old = followed
        if (old == null) {
            distance = controller.position * scene - before
            velocity = -pace
        } else if (newTarget != target) {
            distance += old - before
            velocity += followedVelocity - pace
        }
        target = newTarget

        // A spring without bounce, solved exactly, so that the frame rate makes no difference.
        val push = velocity + distance * orbit.eagerness
        val fade = exp(-orbit.eagerness * seconds)
        distance = (distance + push * seconds) * fade
        velocity = (velocity - push * (orbit.eagerness * seconds)) * fade

        followed = after
        followedVelocity = pace
        val position = after + distance
        controller.jumpTo(Offset(position.x / scene.width, position.y / scene.height))
    }
}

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
