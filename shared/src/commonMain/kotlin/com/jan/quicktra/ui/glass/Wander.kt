package com.jan.quicktra.ui.glass

import kotlin.random.Random

/**
 * A number that drifts randomly inside [range], with no jumps and no sharp turns.
 *
 * It follows a quadratic B-spline through random points. The curve always stays between its
 * points, so it cannot leave the range.
 */
internal class Wander(
    private val range: ClosedFloatingPointRange<Float>,
    private val secondsPerPoint: Float,
    private val random: Random,
) {
    private var previous = randomPoint()
    private var current = randomPoint()
    private var next = randomPoint()
    private var progress = 0f

    var value = valueAtProgress()
        private set

    fun advance(seconds: Float) {
        progress += seconds / secondsPerPoint
        while (progress >= 1f) {
            progress -= 1f
            previous = current
            current = next
            next = randomPoint()
        }
        value = valueAtProgress()
    }

    private fun randomPoint(): Float =
        range.start + random.nextFloat() * (range.endInclusive - range.start)

    private fun valueAtProgress(): Float {
        val t = progress
        val spline = 0.5f * (1 - t) * (1 - t) * previous +
            (0.5f + t * (1 - t)) * current +
            0.5f * t * t * next
        // Only guards against float rounding.
        return spline.coerceIn(range)
    }
}
