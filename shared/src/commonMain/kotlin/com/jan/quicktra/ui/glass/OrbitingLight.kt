package com.jan.quicktra.ui.glass

import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.snapshotFlow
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
import kotlinx.coroutines.flow.first

private const val MAX_STEP_SECONDS = 0.1f

/** Of the scene. Where the light goes while loading and while a sheet is open. */
internal val CENTER = Offset(0.5f, 0.5f)

// Closer than this, and slower than this per second, the light has arrived. In pixels.
private const val ARRIVED = 0.25f

// Further away than this it is gliding. Less is only a hand that doesn't hold still.
private val GLIDE_DISTANCE = 16.dp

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
)

/**
 * Keeps the [light] going around the [GlassScene] this is in while the screen is visible. When it
 * gets a [LightState.target], it glides there and stays. Once that is null again, it glides back to
 * the path and always starts at its top center. While [LightState.isLoading], it stays in the center
 * of the scene instead, and then goes on along the path where it left it.
 *
 * It sets the position all the time, so nothing else can. Only once the light has come to rest at a
 * target, it stops until there is somewhere else to go: every frame draws the whole screen.
 */
@Composable
fun OrbitingLightEffect(light: LightState, orbit: LightOrbit = LightOrbit()) {
    val scene = LocalGlassScene.current
    val density = LocalDensity.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val orbiter = remember(light, orbit) { LightOrbiter(light, orbit) }

    LaunchedEffect(orbiter, scene, density, lifecycleOwner) {
        lifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
            while (true) {
                forEachFrame { seconds ->
                    orbiter.advance(seconds, scene.size, density)
                    !orbiter.isResting
                }
                val size = scene.size
                snapshotFlow { orbiter.goal != orbiter.target || scene.size != size }.first { it }
            }
        }
    }
}

/**
 * Calls [onFrame] on every frame until it returns false, with the time since the one before. After a
 * pause that is short.
 */
internal suspend fun forEachFrame(onFrame: (seconds: Float) -> Boolean) {
    var last = withFrameNanos { it }
    var goesOn = true
    while (goesOn) {
        withFrameNanos { now ->
            goesOn = onFrame(((now - last) / 1_000_000_000f).coerceAtMost(MAX_STEP_SECONDS))
            last = now
        }
    }
}

/**
 * The light follows the path or a target. What eases is only how far it is from that, so it stays
 * exactly on the path, corners included, once it is there.
 */
internal class LightOrbiter(
    private val light: LightState,
    private val orbit: LightOrbit,
) {
    private var round = 0f

    // What the light follows, in pixels. Null before the first step.
    private var followed: Offset? = null
    private var followedVelocity = Offset.Zero

    /** The [goal] at the last step. */
    var target: Offset? = null
        private set

    // The light as seen from there.
    private var distance = Offset.Zero
    private var velocity = Offset.Zero

    /** Where the light should be right now, as a fraction of the scene. Null on the path. */
    val goal: Offset? get() = if (light.isLoading) CENTER else light.target?.plus(light.nudge)

    /** True while more steps would change nothing, until there is another [goal]. */
    var isResting = false
        private set

    fun advance(seconds: Float, scene: Size, density: Density) {
        if (seconds <= 0f || scene.isEmpty()) return

        val path = Rect(Offset.Zero, scene)
            .deflate((orbit.inset * scene.width).coerceAtMost(scene.minDimension / 2f))
        val radius = with(density) { orbit.cornerRadius.toPx() }
        val newTarget = goal
        // The path waits for the light: it moves on only while the light is on it.
        if (light.target != null) round = topCenterOfRoundedRect(path, radius)
        val start = pointOnRoundedRect(path, radius, round)
        if (newTarget == null) round = (round + seconds / orbit.secondsPerRound) % 1f
        val end = pointOnRoundedRect(path, radius, round)

        val before = newTarget?.times(scene) ?: start
        val after = newTarget?.times(scene) ?: end
        val pace = (after - before) / seconds

        // Something else to follow: where the light is and how fast it goes stays the same.
        val old = followed
        if (old == null) {
            distance = light.position * scene - before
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

        isResting = newTarget != null &&
            distance.getDistance() < ARRIVED && velocity.getDistance() < ARRIVED
        if (isResting) {
            distance = Offset.Zero
            velocity = Offset.Zero
        }
        light.isGliding = distance.getDistance() > with(density) { GLIDE_DISTANCE.toPx() }

        followed = after
        followedVelocity = pace
        val position = after + distance
        light.position = Offset(position.x / scene.width, position.y / scene.height)
    }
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

/** The share at which [pointOnRoundedRect] is in the middle of the top side. */
internal fun topCenterOfRoundedRect(rect: Rect, cornerRadius: Float): Float {
    val radius = cornerRadius.coerceAtMost(rect.minDimension / 2f)
    val width = rect.width - 2 * radius
    val height = rect.height - 2 * radius
    return width / 2 / (2 * (width + height + PI.toFloat() * radius))
}
