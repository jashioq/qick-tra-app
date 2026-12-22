package com.jan.quicktra.presentation.main.screen1

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.compose.dropUnlessResumed
import androidx.navigation3.runtime.result.ResultEffect
import com.jan.quicktra.presentation.main.screen2.SCREEN2_TEXT_RESULT_KEY
import org.koin.compose.viewmodel.koinViewModel

@Composable
fun Screen1Screen(
    onOpenScreen2: (text: String) -> Unit,
    viewModel: Screen1ViewModel = koinViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()

    ResultEffect<String>(resultKey = SCREEN2_TEXT_RESULT_KEY) { value ->
        viewModel.onAction(Screen1Action.ResultReceived(value))
    }

    // Drops clicks once this screen is no longer resumed. Not a full double tap guard: see README.
    val openScreen2 = dropUnlessResumed { onOpenScreen2(state.text) }

    Screen1Content(
        state = state,
        onAction = { action ->
            when (action) {
                Screen1Action.OpenScreen2Clicked -> openScreen2()
                else -> viewModel.onAction(action)
            }
        },
    )
}
