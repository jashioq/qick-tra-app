package com.jan.quicktra.ui.glass

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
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

class TiltingLightEffectTest {

    private val sensor = object : TiltSensor {
        override var speed by mutableStateOf(Offset.Zero)
        var isRunning = false
        override fun start() { isRunning = true }
        override fun stop() { isRunning = false }
    }
    private val owner = object : LifecycleOwner {
        override val lifecycle = LifecycleRegistry.createUnsafe(this)
            .apply { currentState = Lifecycle.State.STARTED }
    }
    private val light = LightState()
    private var time = 0L

    // Twice as high as wide.
    private val scene = ImageComposeScene(20, 40, Density(1f)) {
        CompositionLocalProvider(LocalLifecycleOwner provides owner) {
            GlassScene(light) { TiltingLightEffect(LightTilt(), sensor) }
        }
    }

    @AfterTest
    fun close() = scene.close()

    private fun frames(count: Int) = repeat(count) { scene.render(time).also { time += 16_000_000L } }

    @Test
    fun theCircleIsAsWideAsTheScreen() {
        frames(3)
        sensor.speed = Offset(20f, 0f)
        frames(30)
        assertEquals(0.5f, light.nudge.x, 0.01f)

        sensor.speed = Offset(0f, 20f)
        frames(60)
        assertEquals(0.25f, light.nudge.y, 0.01f)
    }

    @Test
    fun aScreenThatStopsTurnsTheSensorOffAndLetsTheLightGo() {
        frames(3)
        sensor.speed = Offset(20f, 0f)
        frames(10)
        assertTrue(sensor.isRunning)

        owner.lifecycle.currentState = Lifecycle.State.CREATED
        frames(3)
        assertFalse(sensor.isRunning)
        assertEquals(Offset.Zero, light.nudge)
    }
}
