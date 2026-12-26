package com.jan.quicktra.presentation.onboarding

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class LineReplacementTest {

    private val replacement = LineReplacement(startMillis = 1_000f, pixelMillis = 2f, width = 300f)
    private val places = listOf(0f, 60f, 150f, 300f)

    @Test
    fun startsWithTheOldLineAndEndsWithTheNewOne() {
        for (x in places) {
            assertEquals(0f, replacement.gone(x, 1_000f))
            assertEquals(0f, replacement.arrived(x, 1_000f))
            assertEquals(1f, replacement.gone(x, replacement.endMillis))
            assertEquals(1f, replacement.arrived(x, replacement.endMillis))
        }
    }

    @Test
    fun goesFromLeftToRight() {
        val arrived = places.map { replacement.arrived(it, 1_300f) }
        assertEquals(arrived.sortedDescending(), arrived)
        assertTrue(arrived.first() > 0f && arrived.last() == 0f, "$arrived")
    }

    @Test
    fun oldAndNewAreNeverBothStrongAtAPlace() {
        for (millis in 1_000..2_500 step 5) for (x in places) {
            val old = 1f - replacement.gone(x, millis.toFloat())
            val new = replacement.arrived(x, millis.toFloat())
            assertTrue(minOf(old, new) < 0.6f, "$old and $new at $x after $millis")
        }
    }
}
