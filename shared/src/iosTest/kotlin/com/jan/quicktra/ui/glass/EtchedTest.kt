package com.jan.quicktra.ui.glass

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.ImageComposeScene
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertContentEquals
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class EtchedTest {

    private val light = LightState(position = Offset(0.4f, 0.4f))
    private var text by mutableStateOf("6")
    private var style by mutableStateOf(EtchStyle())
    private var atOnce by mutableStateOf(true)
    private var contentDraws = 0
    private var time = 0L

    private val scene = ImageComposeScene(300, 300, Density(3f)) {
        AtOnce {
            Box(Modifier.size(100.dp).glassPlate()) {
                BasicText(
                    text = text,
                    // A fixed size, so that only the text itself tells that it has changed.
                    modifier = Modifier
                        .etched(40.dp, style)
                        .drawBehind { contentDraws++ }
                        .size(60.dp),
                    style = TextStyle(fontSize = 40.sp),
                )
            }
        }
    }

    private val layerScene = ImageComposeScene(300, 300, Density(3f)) {
        AtOnce {
            Box(Modifier.size(100.dp).glassPlate().etched(40.dp, contentKey = text)) {
                // The layer hides from the etching that the text has changed.
                BasicText(
                    text = text,
                    modifier = Modifier.graphicsLayer().size(60.dp),
                    style = TextStyle(fontSize = 40.sp),
                )
            }
        }
    }

    @Composable
    private fun AtOnce(content: @Composable () -> Unit) {
        CompositionLocalProvider(LocalEtchesAtOnce provides atOnce) {
            GlassScene(light) { content() }
        }
    }

    @AfterTest
    fun close() {
        scene.close()
        layerScene.close()
    }

    /** The picture once every change has come through. */
    private fun settled(scene: ImageComposeScene = this.scene): ByteArray {
        repeat(3) { frame(scene) }
        return frame(scene).pixels().bytes
    }

    private fun frame(scene: ImageComposeScene) = scene.render(time).also { time += 16_000_000L }

    @Test
    fun followsItsContent() {
        val six = settled()
        text = "9"
        val nine = settled()
        assertFalse(six.contentEquals(nine), "still shows the old text")

        text = "6"
        assertContentEquals(six, settled())
    }

    @Test
    fun aNewKeyTellsOfContentInALayerOfItsOwn() {
        val six = settled(layerScene)
        text = "9"
        assertFalse(six.contentEquals(settled(layerScene)), "still shows the old text")
    }

    @Test
    fun followsTheLightWithoutDrawingTheContentAgain() {
        val before = settled()
        val draws = contentDraws

        light.position = Offset(0.1f, 0.1f)

        assertFalse(before.contentEquals(settled()))
        assertEquals(draws, contentDraws)
    }

    @Test
    fun followsItsStyle() {
        val before = settled()
        style = EtchStyle(depth = 0.5f)
        assertFalse(before.contentEquals(settled()))
    }

    @Test
    fun glowsWithoutAnyLight() {
        light.brightness = 0f
        fun brightest() = settled().filterIndexed { index, _ -> index % 4 != 3 }
            .maxOf { it.toInt() and 255 }
        val dark = brightest()

        style = EtchStyle(emission = 1f)

        assertTrue(brightest() > dark + 100, "from $dark to ${brightest()}")
    }

    @Test
    fun looksTheSameWhenBlurredInTheBackground() {
        val expected = settled()

        atOnce = false
        text = "9"
        settled()
        text = "6"

        val isSame = (1..200).any {
            platform.posix.usleep(10_000u)
            settled().contentEquals(expected)
        }
        assertTrue(isSame, "never got to the last text")
    }
}
