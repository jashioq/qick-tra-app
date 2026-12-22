package com.jan.quicktra.ui.glass

import kotlin.math.abs
import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertTrue

class WanderTest {

    private val range = 0.2f..0.8f

    @Test
    fun staysInRangeAndNeverJumps() {
        val wander = Wander(range, secondsPerPoint = 2f, random = Random(1))
        var previous = wander.value

        repeat(10_000) {
            wander.advance(0.033f)

            assertTrue(wander.value in range, "out of range: ${wander.value}")
            // The fastest it can go is the whole range in one point interval.
            assertTrue(abs(wander.value - previous) <= 0.6f * 0.033f / 2f + 0.0001f)
            previous = wander.value
        }
    }

    @Test
    fun keepsMoving() {
        val wander = Wander(range, secondsPerPoint = 2f, random = Random(1))

        val values = List(100) {
            wander.advance(1f)
            wander.value
        }

        assertTrue(values.max() - values.min() > 0.2f)
    }
}
