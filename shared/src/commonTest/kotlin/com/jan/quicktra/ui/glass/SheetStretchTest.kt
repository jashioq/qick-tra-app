package com.jan.quicktra.ui.glass

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class SheetStretchTest {

    private val limit = 0.25f

    @Test
    fun followsTheFingerUpToItsHeight() {
        listOf(0f, 0.3f, 1f).forEach { assertEquals(it, stretched(it, limit)) }
    }

    @Test
    fun resistsMoreTheFurtherItIsPulled() {
        val steps = listOf(1f, 1.1f, 1.2f, 1.3f, 1.4f).map { stretched(it, limit) }
            .zipWithNext { a, b -> b - a }
        assertTrue(steps.first() < 0.1f, "no resistance at first: $steps")
        steps.zipWithNext { a, b -> assertTrue(b in 0f..a, "does not resist more: $steps") }
        assertTrue(stretched(100f, limit) < 1f + limit)
    }

    @Test
    fun canBeTakenHoldOfWhilePulled() {
        listOf(0.4f, 1f, 1.05f, 1.5f).forEach {
            assertEquals(it, unstretched(stretched(it, limit), limit), absoluteTolerance = 0.001f)
        }
    }

    @Test
    fun goesWhereItIsHeadedWhenLetGo() {
        assertTrue(staysOpen(progress = 0.8f, velocity = 0f))
        assertFalse(staysOpen(progress = 0.3f, velocity = 0f))
        assertFalse(staysOpen(progress = 0.9f, velocity = -3f))
        assertTrue(staysOpen(progress = 0.3f, velocity = 3f))
    }
}
