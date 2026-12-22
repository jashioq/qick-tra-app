package com.jan.quicktra.presentation.main.screen2

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation3.runtime.result.LocalResultEventBus
import org.koin.compose.viewmodel.koinViewModel
import org.koin.core.parameter.parametersOf

/** Result key under which this screen publishes its text field value. */
const val SCREEN2_TEXT_RESULT_KEY = "screen2_text"

@Composable
fun Screen2Screen(
    text: String,
    viewModel: Screen2ViewModel = koinViewModel { parametersOf(text) },
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val resultEventBus = LocalResultEventBus.current

    LaunchedEffect(state.text) {
        resultEventBus.sendResult(resultKey = SCREEN2_TEXT_RESULT_KEY, result = state.text)
    }

    Screen2Content(state = state, onAction = viewModel::onAction)
}
