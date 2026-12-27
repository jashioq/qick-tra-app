package com.jan.quicktra.ui.glass

import androidx.compose.animation.core.AnimationVector1D
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.SpringSpec
import androidx.compose.animation.core.TargetBasedAnimation
import androidx.compose.animation.core.VectorConverter
import androidx.compose.animation.core.spring
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

/** How much bigger than normal the sheet is before it has come up. It is close to the eye there. */
private const val SHEET_EXTRA_SCALE = 0.09f

/** How much smaller everything under the sheet gets. */
internal const val RECEDING_SCALE = 0.08f

/** How much lighter than the frosted sheet behind the screens this one is, see [GlassSurface]. */
private const val SHEET_PALENESS = 0.14f

// Slow enough to see the sheet settle, and so softly damped that it barely swings.
private val OPENING = spring<Float>(dampingRatio = 0.86f, stiffness = 170f)
private val CLOSING = spring<Float>(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = 230f)

// After it has been dragged or pulled.
private val SPRINGING_BACK = spring<Float>(dampingRatio = 0.6f, stiffness = 260f)

// More than 0, so that it is drawn.
private const val OUT_OF_SIGHT = 0.0001f
private const val FRAMES_OUT_OF_SIGHT = 3

// As long as two frames at 60 per second.
private const val LONGEST_STEP_NANOS = 34_000_000L

// When let go, it goes to where it would be this much later.
private const val LOOKAHEAD_SECONDS = 0.2f

// In heights of the sheet per second. A harder flick would throw it too far.
private const val MAX_VELOCITY = 5f

/** @param maxHeight of the whole sheet, as a share of the height of the scene. */
internal class GlassSheetContent(val maxHeight: Float, val body: @Composable () -> Unit)

/**
 * The one sheet of a [GlassScene]. Its [progress] is all that moves: the sheet, what is under it and
 * the light on both are derived from it. So they are always in step, whether it is driven by an
 * animation or a finger.
 */
@Stable
internal class GlassSheetState(private val coroutineScope: CoroutineScope) {

    /** 0 is out of sight, 1 is open. Above 1 it is pulled up further than it wants to go. */
    var progress by mutableFloatStateOf(0f)
        private set

    /** Whether it is open or on its way there. */
    var isOpen by mutableStateOf(false)
        private set

    /** What is on it. Null once it is out of sight. */
    var content: GlassSheetContent? by mutableStateOf(null)
        private set

    /** Where it is when it is open, in pixels of the scene. */
    var place by mutableStateOf(Rect.Zero)

    /** How far it moves up to get there. */
    var travel by mutableFloatStateOf(0f)

    /** How far it can be pulled up from there at most, however long the finger's way is. */
    var maxStretch by mutableFloatStateOf(0f)

    /** It comes from close to the light. */
    val surface = GlassSurface(paleness = SHEET_PALENESS) { (1f - progress).coerceAtLeast(0f) }

    /** Everything under it moves away from the light. */
    val surfaceBelow = GlassSurface { -progress }

    val scale: Float get() = 1f + SHEET_EXTRA_SCALE * (1f - progress)
    val backdropScale: Float get() = 1f - RECEDING_SCALE * progress

    /** How far below its [place] its top edge is, in pixels. */
    val shift: Float get() = (1f - progress) * travel

    /** Where it is now. It gets smaller around the middle of its top edge, which stays with the finger. */
    val bounds: Rect
        get() {
            val size = Size(place.width * scale, place.height * scale)
            return Rect(Offset(place.center.x - size.width / 2f, place.top + shift), size)
        }

    private var owner: Any? = null
    private var onDismiss: () -> Unit = {}
    private var motion: Job? = null
    private var isWarmingUp = false

    /** Draws a sheet with [content] as if it were open, for [ShaderWarmUp]. Nobody can use it. */
    fun warmUp(content: GlassSheetContent) {
        if (this.content != null) return
        isWarmingUp = true
        this.content = content
        progress = 1f
    }

    fun endWarmUp() {
        if (!isWarmingUp) return
        isWarmingUp = false
        progress = 0f
        content = null
        travel = 0f
    }

    /** [owner] tells sheets apart: a new one can open while the last one is still closing. */
    fun open(owner: Any, onDismiss: () -> Unit, content: GlassSheetContent) {
        if (isWarmingUp) {
            // Takes its place, and comes up from below like any other.
            isWarmingUp = false
            progress = 0f
        }
        this.owner = owner
        this.onDismiss = onDismiss
        this.content = content
        isOpen = true
        move(OPENING)
    }

    /** Does nothing if [owner] no longer has the sheet, or the user has closed it already. */
    fun close(owner: Any) {
        if (this.owner !== owner || !isOpen) return
        isOpen = false
        move(CLOSING)
    }

    /** Closes it for the user, and tells the owner. */
    fun dismiss(velocity: Float = 0f) {
        if (!isOpen) return
        isOpen = false
        move(CLOSING, velocity)
        onDismiss()
    }

    /** Stops it where it is, for a finger to take over. Not once it closes: nothing would go on with it. */
    fun hold() {
        if (isOpen) motion?.cancel()
    }

    /** Moves it along with a finger, by [delta] pixels down. */
    fun drag(delta: Float) {
        if (travel <= 0f || !isOpen) return
        hold()
        val limit = maxStretch / travel
        progress = stretched(unstretched(progress, limit) - delta / travel, limit).coerceAtLeast(0f)
    }

    /** Lets go of it, at a [velocity] in pixels per second down. */
    fun release(velocity: Float) {
        if (travel <= 0f || !isOpen) return
        val upwards = (-velocity / travel).coerceIn(-MAX_VELOCITY, MAX_VELOCITY)
        if (staysOpen(progress, upwards)) move(SPRINGING_BACK, upwards) else dismiss(upwards)
    }

    /** To where [isOpen] says. The [velocity] is that of [progress], per second. */
    private fun move(spec: SpringSpec<Float>, velocity: Float = 0f) {
        val target = if (isOpen) 1f else 0f
        motion?.cancel()
        motion = coroutineScope.launch {
            // Its content has to be measured first.
            snapshotFlow { travel }.first { it > 0f }
            if (progress <= 0f && target > 0f) drawOutOfSight()
            animateSmoothly(
                TargetBasedAnimation(
                    spring(spec.dampingRatio, spec.stiffness, visibilityThreshold = 0.0005f),
                    Float.VectorConverter,
                    initialValue = progress,
                    targetValue = target,
                    initialVelocity = velocity,
                ),
            )
            if (target == 0f) {
                content = null
                travel = 0f
            }
        }
    }

    /**
     * Its first frames take longer: everything on it is composed and etched, and the screens go into a
     * layer. So they are drawn while it can't be seen yet, and it only starts to move after that.
     */
    private suspend fun drawOutOfSight() {
        progress = OUT_OF_SIGHT
        repeat(FRAMES_OUT_OF_SIGHT) { withFrameNanos {} }
    }

    /** A frame that takes too long holds the sheet up for a moment, but never makes it jump. */
    private suspend fun animateSmoothly(animation: TargetBasedAnimation<Float, AnimationVector1D>) {
        var played = 0L
        var last = withFrameNanos { it }
        while (!animation.isFinishedFromNanos(played)) {
            withFrameNanos { now ->
                played += (now - last).coerceIn(0L, LONGEST_STEP_NANOS)
                last = now
                progress = animation.getValueFromNanos(played).coerceAtLeast(0f)
            }
        }
        progress = animation.targetValue
    }
}

/** Whether a sheet that is let go at [progress] opens again. [velocity] is upwards, per second. */
internal fun staysOpen(progress: Float, velocity: Float): Boolean =
    progress + velocity * LOOKAHEAD_SECONDS > 0.5f

// How closely it follows the finger at first. Less than 1, so it resists from the start.
private const val GIVE = 0.55f

/**
 * Where the sheet is when the finger has taken it to [pulled]. Up to 1 it follows the finger. From
 * there on it resists more and more, and never gets further than [limit].
 */
internal fun stretched(pulled: Float, limit: Float): Float {
    if (pulled <= 1f || limit <= 0f) return minOf(pulled, 1f)
    val strain = GIVE * (pulled - 1f) / limit
    return 1f + limit * strain / (strain + 1f)
}

/** The other way round, for a finger that takes hold of a sheet that is pulled up already. */
internal fun unstretched(progress: Float, limit: Float): Float {
    if (progress <= 1f || limit <= 0f) return progress
    val share = ((progress - 1f) / limit).coerceAtMost(0.99f)
    return 1f + limit / GIVE * share / (1f - share)
}
