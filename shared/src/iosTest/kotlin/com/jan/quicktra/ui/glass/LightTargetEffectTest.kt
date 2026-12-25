package com.jan.quicktra.ui.glass

import androidx.compose.runtime.Composable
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
import kotlin.test.assertNull

/** Two screens that want the light in different places, while one slides over to the other. */
class LightTargetEffectTest {

    private class Owner : LifecycleOwner {
        override val lifecycle = LifecycleRegistry.createUnsafe(this)
            .apply { currentState = Lifecycle.State.STARTED }
    }

    private val top = Offset(0.5f, 0f)
    private val center = Offset(0.5f, 0.5f)
    private val light = LightState()
    private val newOwner = Owner()
    private var showsOld by mutableStateOf(true)
    private var showsNew by mutableStateOf(false)
    private var time = 0L

    private val scene = ImageComposeScene(20, 20, Density(1f)) {
        GlassScene(light) {
            if (showsOld) Screen(Owner(), top)
            if (showsNew) Screen(newOwner, center)
        }
    }

    @Composable
    private fun Screen(owner: Owner, target: Offset) =
        CompositionLocalProvider(LocalLifecycleOwner provides owner) { LightTargetEffect(target) }

    @AfterTest
    fun close() = scene.close()

    private fun frames() = repeat(3) { scene.render(time).also { time += 16_000_000L } }

    @Test
    fun theNewScreenKeepsTheLightWhenTheOldOneGoes() {
        frames()
        assertEquals(top, light.target)
        showsNew = true
        frames()
        assertEquals(center, light.target)
        showsOld = false
        frames()
        assertEquals(center, light.target)
    }

    @Test
    fun theOldScreenGetsTheLightBackWhenTheNewOneGoes() {
        frames()
        showsNew = true
        frames()
        showsNew = false
        frames()
        assertEquals(top, light.target)
    }

    @Test
    fun aScreenThatStopsLetsTheLightGoBeforeItIsGone() {
        showsOld = false
        showsNew = true
        frames()
        assertEquals(center, light.target)
        newOwner.lifecycle.currentState = Lifecycle.State.CREATED
        assertNull(light.target)
    }
}
