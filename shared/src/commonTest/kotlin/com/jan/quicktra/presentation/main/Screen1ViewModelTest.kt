package com.jan.quicktra.presentation.main

import androidx.compose.ui.geometry.Offset
import com.jan.quicktra.presentation.MainDispatcherTest
import com.jan.quicktra.presentation.main.screen1.Screen1Action
import com.jan.quicktra.presentation.main.screen1.Screen1ViewModel
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest

@OptIn(ExperimentalCoroutinesApi::class)
class Screen1ViewModelTest : MainDispatcherTest() {

    private val viewModel = Screen1ViewModel()

    private val plate = Offset(0.5f, 0.2f)

    private fun click(center: Offset = plate) =
        viewModel.onAction(Screen1Action.PlateClicked(center))

    private fun TestScope.advance(millis: Long) {
        advanceTimeBy(millis)
        runCurrent()
    }

    private val litPlate get() = viewModel.state.value.litPlate

    @Test
    fun aClickLightsUpThePlateForFiveSeconds() = runTest {
        assertNull(litPlate)
        click()

        advance(4_999)
        assertEquals(plate, litPlate)
        advance(1)
        assertNull(litPlate)
    }

    @Test
    fun anotherClickStartsTheTimeOver() = runTest {
        click()
        advance(4_000)
        click()

        advance(4_999)
        assertEquals(plate, litPlate)
        advance(1)
        assertNull(litPlate)
    }

    @Test
    fun aClickOnAnotherPlateMovesOnToThatOne() = runTest {
        click(Offset(0.1f, 0.9f))
        advance(4_000)
        click()
        assertEquals(plate, litPlate)

        // The first click's time is over, the second one's isn't.
        advance(4_000)
        assertEquals(plate, litPlate)
    }
}
