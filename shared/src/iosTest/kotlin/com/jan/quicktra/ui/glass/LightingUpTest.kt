package com.jan.quicktra.ui.glass

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.ImageComposeScene
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.unit.Density
import kotlin.math.abs
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/** The app starts out as its launch screen, and never gets darker again on its way from there. */
class LightingUpTest {

    private var time = 0L

    private val scene = ImageComposeScene(20, 40, Density(1f)) {
        GlassScene(LightState(), lightsUp = true) {
            FrostedBackground()
        }
    }

    @AfterTest
    fun close() = scene.close()

    /** Red, green and blue in the center. */
    private fun frame(millis: Long = 0): List<Int> {
        time += millis * 1_000_000L
        val pixels = scene.render(time).pixels()
        time += 16_666_667L
        return listOf(0, 1, 2).map { pixels.channel(10, 20, it) }
    }

    @Test
    fun startsAsTheBareSheetAndGetsBrighterEvenly() {
        val dark = Frost().color.toArgb()
        val first = frame()
        listOf(dark shr 16 and 255, dark shr 8 and 255, dark and 255).zip(first) { sheet, shown ->
            assertTrue(abs(shown - sheet) <= 1, "can be seen in the dark: $first")
        }

        // As after an install, when the shaders are compiled.
        repeat(5) { frame() }
        repeat(3) {
            // The end of the warm-up can change the last bit, which nobody sees.
            first.zip(frame(millis = 700)) { before, now ->
                assertTrue(abs(now - before) <= 1, "lights up before it is ready: $first, $now")
            }
        }

        val brightness = List(80) { frame().sum() }
        assertTrue(brightness.zipWithNext().all { (a, b) -> b >= a - 2 }, "flickers: $brightness")
        assertTrue(brightness.zipWithNext().all { (a, b) -> b - a < 60 }, "jumps: $brightness")
        assertTrue(brightness.last() > first.sum() + 100, "stays dark: $brightness")
    }

    /** What waits for it moves from the first moment that it can be seen, and not before. */
    @Test
    fun isVisibleAsSoonAsItGetsBrighter() {
        var state: GlassSceneState? = null
        val scene = ImageComposeScene(20, 40, Density(1f)) {
            GlassScene(LightState(), lightsUp = true) {
                state = LocalGlassScene.current
                FrostedBackground()
            }
        }
        try {
            val frames = List(100) {
                val red = scene.render(time).pixels().channel(10, 20, 0)
                time += 16_666_667L
                red to state!!.isVisible
            }
            val dark = frames.first().first
            val visibleAt = frames.indexOfFirst { it.second }
            val brighterAt = frames.indexOfFirst { it.first > dark + 1 }
            assertTrue(visibleAt in 1..brighterAt, "visible at $visibleAt, brighter at $brighterAt")
            assertTrue(brighterAt - visibleAt < 20, "visible at $visibleAt, brighter at $brighterAt")
        } finally {
            scene.close()
        }
    }

    /** Drawn in time, but not shown: the thread that draws is busy with the shaders. */
    @Test
    fun waitsUntilFramesGetToTheScreen() {
        var isStuck = true
        var shown = 0
        val scene = ImageComposeScene(20, 40, Density(1f)) {
            CompositionLocalProvider(LocalFrameOnScreen provides { if (isStuck) 0 else shown++ }) {
                GlassScene(LightState(), lightsUp = true) { FrostedBackground() }
            }
        }
        fun center() = scene.render(time).pixels().channel(10, 20, 0).also { time += 16_666_667L }
        try {
            val dark = center()
            repeat(60) { assertEquals(dark, center()) }
            isStuck = false
            repeat(80) { center() }
            assertTrue(center() > dark + 30)
        } finally {
            scene.close()
        }
    }
}
