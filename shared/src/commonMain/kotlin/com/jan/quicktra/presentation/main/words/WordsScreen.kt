package com.jan.quicktra.presentation.main.words

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.jan.quicktra.presentation.main.LIGHT_ABOVE_BAR
import com.jan.quicktra.ui.glass.LightTargetEffect
import org.koin.compose.viewmodel.koinViewModel

@Composable
fun WordsScreen(
    onOpenWord: (word: String) -> Unit,
    viewModel: WordsViewModel = koinViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val lifecycle = LocalLifecycleOwner.current.lifecycle

    LightTargetEffect(if (state.isInputFocused) LIGHT_ABOVE_BAR else null)

    WordsContent(
        state = state,
        onAction = { action ->
            when (action) {
                // What dropUnlessResumed does, for a click with an argument.
                is WordsAction.WordClicked ->
                    if (lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED)) {
                        viewModel.onAction(action)
                        onOpenWord(action.word)
                    }

                else -> viewModel.onAction(action)
            }
        },
    )
}
