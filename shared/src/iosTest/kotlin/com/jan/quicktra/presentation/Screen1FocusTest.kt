package com.jan.quicktra.presentation

import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.ImageComposeScene
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.input.pointer.PointerType
import androidx.compose.ui.unit.Density
import com.jan.quicktra.presentation.main.screen1.Screen1Action
import com.jan.quicktra.presentation.main.screen1.Screen1Content
import com.jan.quicktra.presentation.main.screen1.Screen1State
import com.jan.quicktra.ui.glass.GlassScene
import com.jan.quicktra.ui.glass.LightState
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class Screen1FocusTest {

    private var state by mutableStateOf(Screen1State())
    private var isFocused = false
    private var time = 0L

    private val scene = ImageComposeScene(220, 420, Density(1f)) {
        MaterialTheme {
            GlassScene(LightState()) {
                Screen1Content(
                    state = state,
                    onAction = { if (it is Screen1Action.InputFocusChanged) isFocused = it.isFocused },
                )
            }
        }
    }

    @AfterTest
    fun close() = scene.close()

    // The bar is 56 high, 24 from the sides and 16 from the top.
    private val input = Offset(60f, 44f)
    private val button = Offset(168f, 44f)
    private val below = Offset(110f, 300f)

    private fun frames() = repeat(5) { scene.render(time).also { time += 16_000_000L } }

    private fun tap(position: Offset) {
        frames()
        listOf(PointerEventType.Press, PointerEventType.Release).forEach {
            scene.sendPointerEvent(it, position, type = PointerType.Touch, timeMillis = time / 1_000_000)
            frames()
        }
    }

    @Test
    fun onlyATapOutsideTheBarTakesTheFocus() {
        tap(input)
        assertTrue(isFocused, "not focused by a tap")
        // There is no text, so the button does nothing.
        tap(button)
        assertTrue(isFocused, "lost by a tap on the bar")
        tap(below)
        assertFalse(isFocused, "kept after a tap below the bar")
    }

    @Test
    fun translatingTakesTheFocus() {
        tap(input)
        state = state.copy(isTranslating = true)
        frames()
        assertFalse(isFocused)
    }
}
