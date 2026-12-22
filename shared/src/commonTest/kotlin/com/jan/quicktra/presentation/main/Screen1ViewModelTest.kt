package com.jan.quicktra.presentation.main

import androidx.compose.ui.geometry.Offset
import com.jan.quicktra.presentation.MainDispatcherTest
import com.jan.quicktra.presentation.main.screen1.Screen1Action
import com.jan.quicktra.presentation.main.screen1.Screen1ViewModel
import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertTrue
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest

@OptIn(ExperimentalCoroutinesApi::class)
class Screen1ViewModelTest : MainDispatcherTest() {

    private val viewModel = Screen1ViewModel()

    private fun click() = viewModel.onAction(Screen1Action.PlateClicked(Offset(0.5f, 0.5f)))

    private fun TestScope.advance(millis: Long) {
        advanceTimeBy(millis)
        runCurrent()
    }

    private val bright get() = viewModel.state.value.isLightBright

    @Test
    fun aClickBrightensTheLightForFiveSeconds() = runTest {
        assertFalse(bright)
        click()

        advance(4_999)
        assertTrue(bright)
        advance(1)
        assertFalse(bright)
    }

    @Test
    fun anotherClickStartsTheTimeOver() = runTest {
        click()
        advance(4_000)
        click()

        advance(4_999)
        assertTrue(bright)
        advance(1)
        assertFalse(bright)
    }
}
