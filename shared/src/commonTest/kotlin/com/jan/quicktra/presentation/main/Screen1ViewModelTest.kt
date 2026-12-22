package com.jan.quicktra.presentation.main

import com.jan.quicktra.presentation.MainDispatcherTest
import com.jan.quicktra.presentation.main.screen1.Screen1Action
import com.jan.quicktra.presentation.main.screen1.Screen1State
import com.jan.quicktra.presentation.main.screen1.Screen1ViewModel
import kotlin.test.Test
import kotlin.test.assertEquals

class Screen1ViewModelTest : MainDispatcherTest() {

    private val viewModel = Screen1ViewModel()

    @Test
    fun textChangedUpdatesText() {
        viewModel.onAction(Screen1Action.TextChanged("hello"))

        assertEquals(Screen1State(text = "hello"), viewModel.state.value)
    }

    @Test
    fun resultReceivedReplacesText() {
        viewModel.onAction(Screen1Action.TextChanged("before"))

        viewModel.onAction(Screen1Action.ResultReceived("after"))

        assertEquals(Screen1State(text = "after"), viewModel.state.value)
    }
}
