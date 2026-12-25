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
import com.jan.quicktra.domain.model.TranslatedWord
import com.jan.quicktra.presentation.main.words.WordsAction
import com.jan.quicktra.presentation.main.words.WordsContent
import com.jan.quicktra.presentation.main.words.WordsState
import com.jan.quicktra.ui.glass.GlassScene
import com.jan.quicktra.ui.glass.LightState
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class WordsFocusTest {

    private var state by mutableStateOf(
        WordsState(words = listOf(TranslatedWord("駅", "eki", "station", ""))),
    )
    private val clicked = mutableListOf<String>()
    private var time = 0L

    private val scene = ImageComposeScene(220, 420, Density(1f)) {
        MaterialTheme {
            GlassScene(LightState()) {
                WordsContent(
                    state = state,
                    onAction = {
                        when (it) {
                            is WordsAction.InputFocusChanged ->
                                state = state.copy(isInputFocused = it.isFocused)
                            is WordsAction.QueryChanged -> Unit
                            is WordsAction.WordClicked -> clicked += it.word
                        }
                    },
                )
            }
        }
    }

    @AfterTest
    fun close() = scene.close()

    // The same places as on Screen1.
    private val input = Offset(60f, 44f)
    private val button = Offset(168f, 44f)
    private val below = Offset(110f, 300f)
    private val firstWord = Offset(110f, 128f)

    private fun frames() = repeat(5) { scene.render(time).also { time += 16_000_000L } }

    private fun tap(position: Offset) {
        frames()
        listOf(PointerEventType.Press, PointerEventType.Release).forEach {
            scene.sendPointerEvent(it, position, type = PointerType.Touch, timeMillis = time / 1_000_000)
            frames()
        }
    }

    @Test
    fun aTapBelowTheBarTakesTheFocus() {
        tap(input)
        assertTrue(state.isInputFocused, "not focused by a tap")
        tap(below)
        assertFalse(state.isInputFocused, "kept after a tap below the bar")
    }

    @Test
    fun theButtonGivesAndTakesTheFocus() {
        tap(button)
        assertTrue(state.isInputFocused, "not focused by the button")
        tap(button)
        assertFalse(state.isInputFocused, "kept after the button")
    }

    @Test
    fun aTapOnAWordOpensItAndTakesTheFocus() {
        tap(input)
        tap(firstWord)
        assertEquals(listOf("駅"), clicked)
        assertFalse(state.isInputFocused, "kept after opening a word")
    }
}
