package com.jan.quicktra.ui.glass

import kotlin.math.abs
import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertTrue

class HueWanderTest {

    private val wander = HueWander(50f..130f, secondsPerPoint = 2f, random = Random(1))

    @Test
    fun staysOnTheWheelAndNeverJumps() {
        var previous = wander.value

        repeat(10_000) {
            wander.advance(0.033f)

            assertTrue(wander.value in 0f..360f, "out of range: ${wander.value}")
            // Around the wheel, so from 359 to 1 is 2.
            val change = abs(wander.value - previous).let { minOf(it, 360f - it) }
            // The fastest it can go is the longest step in one point interval.
            assertTrue(change <= 130f * 0.033f / 2f + 0.001f, "changed by $change")
            previous = wander.value
        }
    }

    @Test
    fun visitsTheWholeWheelEvenly() {
        val perColor = IntArray(12)

        repeat(12_000) {
            wander.advance(1f)
            perColor[(wander.value / 30f).toInt().coerceAtMost(11)]++
        }

        assertTrue(perColor.all { it in 700..1_300 }, perColor.joinToString())
    }
}
