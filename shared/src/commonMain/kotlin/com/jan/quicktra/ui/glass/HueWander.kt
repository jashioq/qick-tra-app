package com.jan.quicktra.ui.glass

import kotlin.random.Random

/**
 * A hue that drifts randomly around the whole color wheel, with no jumps and no sharp turns.
 *
 * It follows a quadratic B-spline through random points. Each point is one of [steps] away from the
 * last, in either direction, so the next color is always clearly another one.
 */
internal class HueWander(
    private val steps: ClosedFloatingPointRange<Float>,
    private val secondsPerPoint: Float,
    private val random: Random,
) {
    // Not limited to one turn of the wheel. That way it can pass 360 without a jump.
    private var previous = random.nextFloat() * 360f
    private var current = pointAfter(previous)
    private var next = pointAfter(current)
    private var progress = 0f

    /** 0 to 360. */
    var value = valueAtProgress()
        private set

    fun advance(seconds: Float) {
        progress += seconds / secondsPerPoint
        while (progress >= 1f) {
            progress -= 1f
            previous = current
            current = next
            next = pointAfter(next)
        }
        value = valueAtProgress()
    }

    private fun pointAfter(point: Float): Float {
        val step = steps.start + random.nextFloat() * (steps.endInclusive - steps.start)
        return if (random.nextBoolean()) point + step else point - step
    }

    private fun valueAtProgress(): Float {
        val t = progress
        val spline = 0.5f * (1 - t) * (1 - t) * previous +
            (0.5f + t * (1 - t)) * current +
            0.5f * t * t * next
        return spline.mod(360f)
    }
}
