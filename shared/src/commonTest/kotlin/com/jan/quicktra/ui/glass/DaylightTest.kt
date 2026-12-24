package com.jan.quicktra.ui.glass

import androidx.compose.ui.graphics.Color
import kotlin.math.abs
import kotlin.test.Test
import kotlin.test.assertTrue
import kotlinx.datetime.LocalTime

class DaylightTest {

    private val daylight = Daylight()

    private fun colorAt(minuteOfDay: Int) =
        minuteOfDay.mod(24 * 60).let { daylight.colorAt(LocalTime(it / 60, it % 60)) }

    private fun difference(a: Color, b: Color) =
        maxOf(abs(a.red - b.red), abs(a.green - b.green), abs(a.blue - b.blue))

    private fun assertClose(expected: Color, actual: Color) =
        assertTrue(difference(expected, actual) < 0.01f, "$actual, not $expected")

    @Test
    fun goesFromColdThroughWhiteToWarmAndBack() {
        assertClose(daylight.cold, colorAt(10 * 60))
        assertClose(daylight.white, colorAt(16 * 60))
        assertClose(daylight.warm, colorAt(22 * 60))
        assertClose(daylight.white, colorAt(4 * 60))
    }

    @Test
    fun isSymmetricAroundTheWarmestHour() {
        for (minutes in 0..12 * 60 step 10) {
            assertClose(colorAt(22 * 60 - minutes), colorAt(22 * 60 + minutes))
        }
    }

    @Test
    fun changesTooLittleToBeSeenFromMinuteToMinute() {
        // Midnight included. One step of a screen is 1 / 255.
        for (minute in 0 until 24 * 60) {
            assertTrue(difference(colorAt(minute), colorAt(minute + 1)) < 1.5f / 255f, "$minute")
        }
    }
}
