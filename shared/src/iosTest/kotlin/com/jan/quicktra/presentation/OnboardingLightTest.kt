package com.jan.quicktra.presentation

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.ImageComposeScene
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.unit.Density
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.LifecycleRegistry
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.jan.quicktra.presentation.onboarding.ONBOARDING_LIGHT_START
import com.jan.quicktra.presentation.onboarding.OnboardingLightEffect
import com.jan.quicktra.ui.glass.GlassScene
import com.jan.quicktra.ui.glass.LightState
import com.jan.quicktra.ui.glass.OrbitingLightEffect
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import kotlinx.coroutines.delay
import kotlinx.coroutines.runBlocking

class OnboardingLightTest {

    private val owner = object : LifecycleOwner {
        override val lifecycle = LifecycleRegistry.createUnsafe(this)
            .apply { currentState = Lifecycle.State.RESUMED }
    }

    /** Where the light is at each frame. The second it waits is real time, so the frames are as well. */
    private fun positions(start: Offset, seconds: Int): List<Offset> {
        val light = LightState(position = start)
        val scene = ImageComposeScene(40, 80, Density(1f)) {
            CompositionLocalProvider(LocalLifecycleOwner provides owner) {
                GlassScene(light) {
                    OrbitingLightEffect(light)
                    OnboardingLightEffect()
                }
            }
        }
        try {
            return runBlocking {
                List(seconds * 50) {
                    scene.render(it * 20_000_000L)
                    delay(20)
                    light.position
                }
            }
        } finally {
            scene.close()
        }
    }

    @Test
    fun staysAtTheTopForASecondAndThenGoesToTheCenter() {
        val positions = positions(ONBOARDING_LIGHT_START, seconds = 4)

        assertTrue(positions.take(35).all { it == ONBOARDING_LIGHT_START }, "$positions")
        assertTrue(positions.zipWithNext().all { (a, b) -> b.y >= a.y })
        assertEquals(Offset(0.5f, 0.5f), positions.last())
    }

    @Test
    fun goesToTheTopFirstIfItIsElsewhere() {
        val positions = positions(Offset(0.9f, 0.8f), seconds = 6)

        assertTrue(positions.any { it.y < 0.03f }, "$positions")
        assertEquals(Offset(0.5f, 0.5f), positions.last())
    }
}
