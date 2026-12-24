package com.jan.quicktra.ui.glass

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.colorspace.ColorSpaces
import kotlin.math.sqrt
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class LightFlashesTest {

    private val flashes = LightFlashes()

    /** How different two colors look. */
    private fun difference(a: Color, b: Color): Float {
        val first = a.convert(ColorSpaces.Oklab)
        val second = b.convert(ColorSpaces.Oklab)
        val lightness = first.red - second.red
        val greenRed = first.green - second.green
        val blueYellow = first.blue - second.blue
        return sqrt(lightness * lightness + greenRed * greenRed + blueYellow * blueYellow)
    }

    @Test
    fun everyColorIsEquallyDifferentFromTheOneBefore() {
        val steps = (flashes.colors + flashes.colors.first()).zipWithNext(::difference)

        assertTrue(steps.min() > 0.37f, "$steps")
        assertTrue(steps.max() - steps.min() < 0.01f, "$steps")
    }

    @Test
    fun neverFlashesMoreThanThreeTimesASecond() {
        assertTrue(flashes.secondsPerFlash > 1f / 3f)
    }

    @Test
    fun getsBrighterThenDimsBackToNormalInEveryFlash() {
        for (number in 0..5) {
            assertEquals(0f, flashes.strengthAt(number.toFloat()), 0.001f)
            assertEquals(1f, flashes.strengthAt(number + flashes.rise), 0.001f)

            val strengths = List(101) { flashes.strengthAt(number + it / 100f * 0.9999f) }
            val changes = strengths.zipWithNext { a, b -> b - a }
            val peak = (flashes.rise * 100).toInt()
            assertTrue(changes.take(peak - 1).all { it >= 0f }, "$number")
            assertTrue(changes.drop(peak + 1).all { it <= 0f }, "$number")
            // Eased at both ends and at the peak.
            assertTrue(changes.first() < 0.01f && changes.last() > -0.01f, "$number")
        }
    }

    @Test
    fun isStillDimHalfwayBetweenTwoColors() {
        assertTrue(flashes.strengthAt(1f + flashes.rise / 4f) < 0.2f)
    }

    @Test
    fun changesTheColorAtTheStartOfEveryFlash() {
        for (number in 0..2 * flashes.colors.size) {
            val color = flashes.colors[number % flashes.colors.size]
            val before = if (number == 0) Color.Gray else flashes.colors[(number - 1) % flashes.colors.size]

            assertTrue(difference(before, flashes.colorAt(number.toFloat(), Color.Gray)) < 0.005f)
            for (share in listOf(flashes.rise / 2f, flashes.rise, 0.5f, 0.99f)) {
                assertTrue(difference(color, flashes.colorAt(number + share, Color.Gray)) < 0.005f)
            }
        }
    }
}
