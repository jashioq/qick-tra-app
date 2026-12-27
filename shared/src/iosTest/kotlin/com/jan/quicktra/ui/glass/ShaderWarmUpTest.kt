package com.jan.quicktra.ui.glass

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.ImageComposeScene
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.sp
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

/** What is drawn in the dark for the shaders must be gone before anything can be seen. */
class ShaderWarmUpTest {

    private var time = 0L
    private var isOpen by mutableStateOf(false)
    private lateinit var state: GlassSceneState

    private val scene = ImageComposeScene(400, 800, Density(1f)) {
        GlassScene(LightState(), lightsUp = true) {
            state = LocalGlassScene.current
            FrostedBackground()
            GlassBottomSheet(isOpen, onDismiss = { isOpen = false }) { EtchedText("Real", 20.sp) }
        }
    }

    @AfterTest
    fun close() = scene.close()

    private fun frame() {
        scene.render(time)
        time += 16_666_667L
    }

    @Test
    fun aSheetIsDrawnInTheDarkAndGoneBeforeAnythingIsVisible() {
        repeat(2) { frame() }
        assertEquals(1f, state.sheet.progress)
        assertFalse(state.sheet.place.isEmpty)
        assertFalse(state.isVisible)

        while (!state.isVisible) {
            assertTrue(time < 3_000_000_000L, "stays dark")
            frame()
        }
        assertEquals(0f, state.sheet.progress)
        assertNull(state.sheet.content)
    }

    @Test
    fun aSheetThatOpensMeanwhileTakesItsPlace() {
        repeat(2) { frame() }
        isOpen = true
        repeat(200) { frame() }

        assertTrue(state.isVisible)
        assertTrue(state.sheet.isOpen)
        assertNotNull(state.sheet.content)
        assertEquals(1f, state.sheet.progress)
    }
}
