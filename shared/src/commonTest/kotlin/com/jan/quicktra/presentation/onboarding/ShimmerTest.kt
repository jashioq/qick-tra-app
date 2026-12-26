package com.jan.quicktra.presentation.onboarding

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import com.jan.quicktra.ui.glass.Daylight
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import kotlinx.datetime.LocalTime

class ShimmerTest {

    @Test
    fun canBeSeenOnWhiteAtEveryHour() {
        for (hour in 0..23) {
            val luminance = shimmerColor(Daylight().colorAt(LocalTime(hour, 0))).luminance()
            assertTrue(luminance in 0.2f..0.45f, "$luminance at $hour")
        }
    }

    @Test
    fun hasTheColorOfTheLight() {
        // Cold in the morning, warm in the evening.
        val morning = shimmerColor(Daylight().colorAt(LocalTime(10, 0)))
        val evening = shimmerColor(Daylight().colorAt(LocalTime(22, 0)))
        assertTrue(morning.blue > morning.red, "$morning")
        assertTrue(evening.red > evening.blue, "$evening")

        val white = shimmerColor(Color.White)
        assertEquals(white.red, white.green, 0.01f)
        assertEquals(white.red, white.blue, 0.01f)
    }
}
