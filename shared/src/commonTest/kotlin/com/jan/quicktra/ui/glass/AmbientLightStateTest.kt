package com.jan.quicktra.ui.glass

import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotEquals
import kotlin.test.assertTrue

class AmbientLightStateTest {

    @Test
    fun brightnessStaysInTheConfiguredRange() {
        val state = AmbientLightState(GlassSettings(brightness = 0.6f..0.7f), Random(1))

        repeat(1_000) {
            state.advance(0.1f)
            assertTrue(state.light.brightness in 0.6f..0.7f)
        }
    }

    @Test
    fun movementSpeedZeroKeepsTheLightInPlace() {
        val state = AmbientLightState(GlassSettings(movementSpeed = 0f), Random(1))
        val start = state.light

        repeat(100) { state.advance(0.1f) }

        assertEquals(start.position, state.light.position)
        assertNotEquals(start.color, state.light.color)
    }
}
