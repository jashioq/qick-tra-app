package com.jan.quicktra.ui.glass

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.ImageComposeScene
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.unit.Density
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.LifecycleRegistry
import androidx.lifecycle.compose.LocalLifecycleOwner
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/** Whatever waits for a frame makes the phone draw the whole screen, over and over. */
class RestingLightTest {

    private val owner = object : LifecycleOwner {
        override val lifecycle = LifecycleRegistry.createUnsafe(this)
            .apply { currentState = Lifecycle.State.STARTED }
    }
    private val light = LightState()
    private var time = 0L

    private val scene = ImageComposeScene(40, 80, Density(1f)) {
        CompositionLocalProvider(LocalLifecycleOwner provides owner) {
            GlassScene(light) {
                OrbitingLightEffect(light)
                FrostedBackground()
            }
        }
    }

    @AfterTest
    fun close() = scene.close()

    private fun frames(seconds: Int) = repeat(seconds * 60) {
        scene.render(time)
        time += 16_666_667L
    }

    @Test
    fun drawsNothingOnceTheLightIsAtItsTarget() {
        frames(seconds = 1)
        assertTrue(scene.hasInvalidations(), "the light goes around")

        light.target = Offset(0.5f, 0f)
        frames(seconds = 5)

        assertEquals(light.target, light.position)
        assertFalse(scene.hasInvalidations())
    }

    @Test
    fun wakesUpForAnotherTarget() {
        light.target = Offset(0.5f, 0f)
        frames(seconds = 5)

        light.target = Offset(0.5f, 1f)
        frames(seconds = 5)
        assertEquals(light.target, light.position)

        light.target = null
        frames(seconds = 1)
        assertTrue(light.position.y < 1f)
        assertTrue(scene.hasInvalidations())
    }
}
