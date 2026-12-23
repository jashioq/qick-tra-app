package com.jan.quicktra.ui.glass

import androidx.compose.ui.ImageComposeScene
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.unit.dp
import kotlin.test.Test
import kotlin.test.assertEquals

class SpotlightEffectTest {

    @Test
    fun brightensWhileThereIsATargetAndThenGoesBack() {
        val light = LightState(brightness = 0.7f, radius = 400.dp)
        val spotlight = Spotlight(brightness = 1.5f, radius = 600.dp)
        val scene = ImageComposeScene(10, 10) { SpotlightEffect(light, spotlight) }
        var time = 0L
        fun run(millis: Int) = repeat(millis / 16) {
            scene.render(time)
            time += 16_000_000L
        }
        try {
            run(millis = 100)
            light.target = Offset(0.5f, 0.5f)
            run(millis = 500)
            assertEquals(1.5f, light.brightness)
            assertEquals(600.dp, light.radius)

            light.target = null
            run(millis = 1_800)
            assertEquals(0.7f, light.brightness)
            assertEquals(400.dp, light.radius)
        } finally {
            scene.close()
        }
    }
}
