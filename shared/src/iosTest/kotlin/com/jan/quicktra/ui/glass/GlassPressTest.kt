package com.jan.quicktra.ui.glass

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.ImageComposeScene
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.input.pointer.PointerType
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import kotlin.math.abs
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class GlassPressTest {

    private var isEnabled by mutableStateOf(true)
    private var clicks = 0
    private var time = 0L

    // Two plates below each other.
    private val scene = ImageComposeScene(240, 180, Density(1f)) {
        GlassScene(LightState(position = Offset(0.5f, 2f))) {
            FrostedBackground()
            Column(Modifier.padding(20.dp), Arrangement.spacedBy(28.dp)) {
                repeat(2) {
                    GlassButton({ clicks++ }, Modifier.size(200.dp, 56.dp), isEnabled) {}
                }
            }
        }
    }

    @AfterTest
    fun close() = scene.close()

    private fun frames(count: Int): Pixels {
        repeat(count - 1) { scene.render(time).also { time += 16_000_000L } }
        return scene.render(time).pixels().also { time += 16_000_000L }
    }

    private fun send(type: PointerEventType) = scene.sendPointerEvent(
        type, Offset(60f, 48f), type = PointerType.Touch, timeMillis = time / 1_000_000,
    )

    private fun Pixels.brightness(x: Int, y: Int) = (0..2).sumOf { channel(x, y, it) }

    @Test
    fun lightSpreadsFromTheFingerAndDiesAway() {
        val before = frames(3)
        send(PointerEventType.Press)
        val early = frames(5)
        val nearFinger = early.brightness(60, 48) - before.brightness(60, 48)
        val farAway = early.brightness(190, 48) - before.brightness(190, 48)
        assertTrue(nearFinger > 60, "only $nearFinger brighter under the finger")
        assertTrue(farAway < nearFinger, "$farAway far away, $nearFinger under the finger")

        val later = frames(40)
        assertTrue(later.brightness(190, 48) - before.brightness(190, 48) > 60)
        // The other plate has nothing to do with it.
        assertTrue(abs(later.brightness(100, 132) - before.brightness(100, 132)) <= 6)

        send(PointerEventType.Release)
        val after = frames(90)
        assertEquals(1, clicks)
        assertTrue(before.bytes.contentEquals(after.bytes))
    }

    @Test
    fun aQuickTapLightsItUpTooButOnlyIfItCanBeClicked() {
        val before = frames(3)
        send(PointerEventType.Press)
        send(PointerEventType.Release)
        assertTrue(frames(8).brightness(60, 48) - before.brightness(60, 48) > 60)

        frames(90)
        isEnabled = false
        frames(3)
        send(PointerEventType.Press)
        send(PointerEventType.Release)
        assertTrue(before.bytes.contentEquals(frames(8).bytes))
    }
}
