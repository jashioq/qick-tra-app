package com.jan.quicktra.ui.glass

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.ui.ImageComposeScene
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import kotlin.math.abs
import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class GlassSceneTest {

    @Test
    fun followsEveryLightPropertyWhenSetFromOutside() {
        val light = LightState(position = Offset(0.4f, 0.4f))
        val scene = ImageComposeScene(600, 300, Density(3f)) {
            GlassScene(light) {
                FrostedBackground()
                Box(Modifier.size(150.dp, 64.dp).glassPlate())
            }
        }
        try {
            scene.render(0L)
            var before = scene.render(16_000_000L).pixels()
            val changes = listOf<Pair<String, () -> Unit>>(
                "position" to { light.position = Offset(0.8f, 0.2f) },
                "color" to { light.color = Color.Red },
                "brightness" to { light.brightness = 0.5f },
                "radius" to { light.radius = 300.dp },
                "depth" to { light.depth = 40.dp },
            )
            changes.forEachIndexed { index, (name, change) ->
                change()
                val after = scene.render(32_000_000L + index * 16_000_000L).pixels()
                assertFalse(before.bytes.contentEquals(after.bytes), "$name changed nothing")
                before = after
            }
        } finally {
            scene.close()
        }
    }

    @Test
    fun plateKeepsItsShapeWhenPartlyOffScreen() {
        // The same plate and light, seen through a window that is 40 dp further right.
        fun view(shift: Int, width: Int) = render(width * 3, 300) {
            // No grain: it follows the screen, not the plate.
            GlassScene(
                light = LightState(Offset((160f - shift) / width, 0.3f)),
                frost = Frost(grainStrength = 0f),
            ) {
                Box(Modifier.offset((20 - shift).dp, 18.dp).size(200.dp, 64.dp).glassPlate())
            }
        }
        val whole = view(shift = 0, width = 240)
        val cut = view(shift = 40, width = 200)
        var largest = 0
        for (y in 0 until 300) for (x in 0 until 600) for (channel in 0..3) {
            val a = whole.channel(x + 120, y, channel)
            val b = cut.channel(x, y, channel)
            largest = maxOf(largest, abs(a - b))
        }
        // Dither follows the screen too, by one step either way.
        assertTrue(largest <= 2, "largest difference: $largest")
    }
}
