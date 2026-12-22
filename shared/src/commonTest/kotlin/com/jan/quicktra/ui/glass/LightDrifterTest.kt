package com.jan.quicktra.ui.glass

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotEquals
import kotlin.test.assertTrue

class LightDrifterTest {

    @Test
    fun staysInsideTheArea() {
        val light = LightState()
        val area = Rect(left = 0.2f, top = 0.6f, right = 0.4f, bottom = 0.7f)
        val drifter = LightDrifter(LightController(light), LightDrift(area = area), Random(1))

        repeat(1_000) {
            drifter.advance(0.1f)
            assertTrue(light.position.x in 0.2f..0.4f)
            assertTrue(light.position.y in 0.6f..0.7f)
        }
    }

    @Test
    fun leavesWhatItDoesNotCoverAlone() {
        val light = LightState(position = Offset(0.1f, 0.2f), color = Color.Red, brightness = 0.3f)

        LightDrifter(LightController(light), LightDrift(area = null), Random(1)).advance(0.1f)
        assertEquals(Offset(0.1f, 0.2f), light.position)
        assertNotEquals(Color.Red, light.color)

        light.color = Color.Red
        LightDrifter(LightController(light), LightDrift(hues = null), Random(1)).advance(0.1f)
        assertNotEquals(Offset(0.1f, 0.2f), light.position)
        assertEquals(Color.Red, light.color)
        assertEquals(0.3f, light.brightness)
    }
}
