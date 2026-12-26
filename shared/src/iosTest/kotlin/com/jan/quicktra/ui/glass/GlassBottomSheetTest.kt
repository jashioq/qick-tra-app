package com.jan.quicktra.ui.glass

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.ImageComposeScene
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.input.pointer.PointerType
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import kotlin.math.abs
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class GlassBottomSheetTest {

    private var isOpen by mutableStateOf(false)
    private var contentHeight by mutableStateOf(100.dp)
    private var isListOpen by mutableStateOf(false)
    private val composedItems = mutableSetOf<Int>()
    private var clicksBelow = 0
    private lateinit var sheet: GlassSheetState
    private val sensor = object : TiltSensor {
        override var speed by mutableStateOf(Offset.Zero)
        var isRunning = false
        override fun start() { isRunning = true }
        override fun stop() { isRunning = false }
    }
    private val light = LightState(position = Offset(0.5f, 0.3f))
    private var time = 0L

    private val scene = ImageComposeScene(WIDTH, HEIGHT, Density(1f)) {
        CompositionLocalProvider(LocalTiltSensor provides sensor) {
            GlassScene(light) {
                sheet = LocalGlassScene.current.sheet
                FrostedBackground()
                Spacer(Modifier.fillMaxSize().glassClickable { clicksBelow++ })
                Spacer(Modifier.size(SQUARE.dp).background(Color.White))
                GlassBottomSheet(isOpen, onDismiss = { isOpen = false }) {
                    Spacer(Modifier.fillMaxWidth().height(contentHeight).glassPlate())
                }
                GlassListSheet(isListOpen, onDismiss = { isListOpen = false }, maxHeight = 0.75f) {
                    items(100) {
                        composedItems += it
                        Spacer(Modifier.fillMaxWidth().height(50.dp).glassPlate())
                    }
                }
            }
        }
    }

    @AfterTest
    fun close() = scene.close()

    private fun frame(millis: Int = 16) = scene.render(time).also { time += millis * 1_000_000L }
    private fun settle() = repeat(80) { frame(millis = 33) }

    private fun open() {
        frame()
        isOpen = true
        settle()
        assertEquals(1f, sheet.progress)
    }

    private fun send(type: PointerEventType, y: Float) {
        scene.sendPointerEvent(type, Offset(WIDTH / 2f, y), type = PointerType.Touch, timeMillis = time / 1_000_000)
        frame()
    }

    /** Slowly, and holds still at the end, so that it isn't a flick. */
    private fun drag(from: Float, by: Float, letGo: Boolean = true) {
        send(PointerEventType.Press, from)
        repeat(10) { send(PointerEventType.Move, from + by * (it + 1) / 10f) }
        repeat(10) { send(PointerEventType.Move, from + by) }
        if (letGo) send(PointerEventType.Release, from + by)
    }

    private val handle get() = sheet.bounds.top + 16f

    @Test
    fun isAsHighAsItsContent() {
        open()
        val before = sheet.place.height
        contentHeight = 160.dp
        settle()
        assertEquals(before + 60f, sheet.place.height)
        assertEquals(1f, sheet.progress)
    }

    @Test
    fun isNeverHigherThanTheScreen() {
        contentHeight = 2000.dp
        open()
        assertTrue(sheet.place.top >= 40f, "top: ${sheet.place.top}")
    }

    @Test
    fun startsTooBigAndCloseToTheLight() {
        frame()
        isOpen = true
        while (sheet.progress <= 0f) frame()
        val scales = mutableListOf(sheet.scale)
        assertTrue(sheet.surface.nearness() > 0.8f)
        settle()
        scales += sheet.scale
        assertTrue(scales.first() > 1.05f && scales.last() == 1f, "$scales")
        assertEquals(0f, sheet.surface.nearness())
        assertEquals(-1f, sheet.surfaceBelow.nearness())
    }

    @Test
    fun aSlowFrameDoesNotMakeItJump() {
        frame()
        isOpen = true
        while (sheet.progress < 0.1f) frame()
        val before = sheet.progress
        frame(millis = 500)
        frame()
        assertTrue(sheet.progress - before < 0.35f, "from $before to ${sheet.progress}")
    }

    @Test
    fun keepsTheLightInTheCenterWhileItIsOpen() {
        frame()
        assertNull(light.target)
        open()
        assertEquals(Offset(0.5f, 0.5f), light.target)
        // Closed by the user, which has to give the light back too.
        send(PointerEventType.Press, 30f)
        send(PointerEventType.Release, 30f)
        frame()
        assertNull(light.target)
    }

    @Test
    fun tiltingMovesTheLightOnlyWhileItIsOpen() {
        frame()
        assertFalse(sensor.isRunning)
        open()
        sensor.speed = Offset(20f, 0f)
        repeat(30) { frame() }
        assertEquals(0.5f, light.nudge.x, 0.01f)

        isOpen = false
        repeat(3) { frame() }
        assertFalse(sensor.isRunning)
        assertEquals(Offset.Zero, light.nudge)
    }

    @Test
    fun blursWhatIsUnderIt() {
        fun sharpest(): Int {
            val pixels = frame().pixels()
            // Across the right edge of the square, wherever that has moved to.
            return (SQUARE / 2..SQUARE * 2).maxOf {
                abs(pixels.channel(it, SQUARE / 2 + 15, 1) - pixels.channel(it + 1, SQUARE / 2 + 15, 1))
            }
        }
        val before = sharpest()
        open()
        assertTrue(sharpest() < before / 3, "from $before to ${sharpest()}")
        isOpen = false
        settle()
        assertEquals(before, sharpest())
    }

    @Test
    fun aTapNextToItClosesItAndNothingElse() {
        open()
        send(PointerEventType.Press, 30f)
        send(PointerEventType.Release, 30f)
        assertFalse(isOpen)
        assertEquals(0, clicksBelow)
        settle()
        assertEquals(0f, sheet.progress)
        assertNull(sheet.content)
    }

    @Test
    fun everythingFollowsTheFinger() {
        open()
        val top = sheet.bounds.top
        drag(from = handle, by = 60f, letGo = false)
        val moved = sheet.bounds.top - top
        // It only starts to follow after the touch slop.
        assertTrue(moved in 35f..60f, "moved by $moved")
        assertTrue(sheet.backdropScale > 1f - RECEDING_SCALE)
        assertTrue(sheet.surface.nearness() > 0f)
    }

    @Test
    fun aShortDragComesBackAndALongOneCloses() {
        open()
        drag(from = handle, by = 45f)
        settle()
        assertTrue(isOpen)
        assertEquals(1f, sheet.progress)

        drag(from = handle, by = 130f)
        assertFalse(isOpen)
        settle()
        assertNull(sheet.content)
    }

    @Test
    fun aTouchWhileItClosesDoesNotStopIt() {
        open()
        isOpen = false
        repeat(6) { frame() }
        assertTrue(sheet.progress in 0.1f..0.9f, "progress: ${sheet.progress}")
        drag(from = sheet.bounds.top + 30f, by = 30f)
        settle()
        assertNull(sheet.content)
    }

    @Test
    fun canBePulledUpALittleAndSpringsBack() {
        open()
        val top = sheet.bounds.top
        drag(from = handle, by = -150f, letGo = false)
        val pulled = top - sheet.bounds.top
        assertTrue(pulled in 15f..80f, "pulled by $pulled")
        send(PointerEventType.Release, handle)
        settle()
        assertEquals(top, sheet.bounds.top)
    }

    @Test
    fun contentThatScrollsTakesItAlongFromItsTop() {
        contentHeight = 2000.dp
        open()
        drag(from = 250f, by = -100f)
        settle()
        assertEquals(1f, sheet.progress, "scrolling up moved the sheet")
        drag(from = 100f, by = 300f)
        settle()
        assertFalse(isOpen, "not closed after the content was back at its top")
    }

    @Test
    fun aLongListStopsAtItsHeightAndScrolls() {
        frame()
        isListOpen = true
        settle()
        assertEquals(HEIGHT * 0.75f, sheet.place.height)
        assertTrue(composedItems.max() < 20, "all of it was composed: ${composedItems.max()}")

        val last = composedItems.max()
        drag(from = 350f, by = -150f)
        settle()
        assertEquals(1f, sheet.progress, "scrolling up moved the sheet")
        assertTrue(composedItems.max() > last, "it did not scroll")

        drag(from = 150f, by = 260f)
        drag(from = 150f, by = 260f)
        settle()
        assertFalse(isListOpen, "not closed after the list was back at its top")
    }

    @Test
    fun showsWhatChangesUnderIt() {
        open()
        val before = frame().pixels()
        light.position = Offset(0.5f, 0.8f)
        val after = frame().pixels()
        val row = (sheet.place.bottom - 6f).toInt()
        assertTrue(
            (0..2).any { before.channel(WIDTH / 2, row, it) != after.channel(WIDTH / 2, row, it) },
        )
    }

    private companion object {
        const val WIDTH = 220
        const val SQUARE = 40
        const val HEIGHT = 420
    }
}
