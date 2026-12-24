package com.jan.quicktra.ui.glass

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.ImageComposeScene
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import kotlin.math.abs
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class FlashingLightEffectTest {

    private val light = LightState(brightness = 0.7f, radius = 400.dp)
    private var normal by mutableStateOf(Color.Gray)
    private val flashes = LightFlashes(brightness = 1.5f, radius = 600.dp)
    private val scene = ImageComposeScene(10, 10) { FlashingLightEffect(light, normal, flashes) }
    private var time = 0L

    /** The brightness after each frame. */
    private fun run(millis: Int) = List(millis / 16) {
        scene.render(time)
        time += 16_000_000L
        light.brightness
    }

    private fun assertNormal() {
        assertEquals(normal, light.color)
        assertEquals(0.7f, light.brightness)
        assertEquals(400.dp, light.radius)
    }

    @Test
    fun flashesOnlyWhileLoading() {
        try {
            run(millis = 500)
            assertNormal()

            light.isLoading = true
            val loading = run(millis = 3_600)
            assertEquals(0.7f, loading.min(), 0.01f)
            assertEquals(1.5f, loading.max(), 0.02f)
            val peaks = loading.windowed(3).count { (a, b, c) -> b > a && b >= c }
            assertTrue(peaks in 7..8, "$peaks flashes")

            light.isLoading = false
            run(millis = 1_000)
            assertNormal()

            normal = Color.LightGray
            run(millis = 50)
            assertNormal()
        } finally {
            scene.close()
        }
    }

    @Test
    fun finishesTheLastFlashWithoutASnap() {
        try {
            // Stops at any point of a flash.
            for (extra in 0..480 step 32) {
                light.isLoading = true
                val brightness = run(millis = 800 + extra).takeLast(2).toMutableList()
                light.isLoading = false
                brightness += run(millis = 1_000)

                val largest = brightness.zipWithNext { a, b -> abs(b - a) }.max()
                assertTrue(largest < 0.25f, "$extra: $largest")
                val peaks = brightness.windowed(3).count { (a, b, c) -> b > a && b >= c }
                assertTrue(peaks <= 1, "$extra: $peaks flashes")
                assertNormal()
            }
        } finally {
            scene.close()
        }
    }
}
