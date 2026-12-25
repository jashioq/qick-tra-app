package com.jan.quicktra.ui.glass

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.ImageComposeScene
import androidx.compose.ui.InternalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEvent
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.unit.Density
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/** The keyboard is outside the scene, so nothing but the text field knows that something was typed. */
class TypingFrameRateTest {

    private var text by mutableStateOf("ab")
    private lateinit var glass: GlassSceneState
    private val focusRequester = FocusRequester()
    private var time = 0L

    private val scene = ImageComposeScene(200, 80, Density(1f)) {
        GlassScene(LightState()) {
            glass = LocalGlassScene.current
            EtchedTextField(
                text = text,
                onTextChange = { text = it },
                onFocusChange = {},
                isFocused = false,
                hint = "",
                modifier = Modifier.fillMaxSize().focusRequester(focusRequester),
            )
        }
    }

    @AfterTest
    fun close() = scene.close()

    private fun frames(count: Int = 5) = repeat(count) {
        scene.render(time)
        time += 16_666_667L
    }

    // There is no other way to make a key event.
    @OptIn(InternalComposeUiApi::class)
    @Test
    fun aTypedKeyGetsTheFullFrameRate() {
        frames()
        focusRequester.requestFocus()
        frames()
        assertFalse(glass.isResponding)

        scene.sendKeyEvent(KeyEvent(Key.Delete, KeyEventType.KeyDown))

        assertEquals("b", text)
        assertTrue(glass.isResponding)
    }
}
