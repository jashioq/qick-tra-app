package com.jan.quicktra.presentation.main.screen1

import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.geometry.Offset
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.jan.quicktra.ui.glass.LightTargetEffect
import com.jan.quicktra.ui.glass.LocalGlassScene
import org.koin.compose.viewmodel.koinViewModel

// Where the light goes while the keyboard is open, right above the bar.
private val TOP_CENTER = Offset(0.5f, 0f)

@Composable
fun Screen1Screen(
    onOpenDetails: (translationId: Long) -> Unit,
    viewModel: Screen1ViewModel = koinViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val light = LocalGlassScene.current.light
    val lifecycle = LocalLifecycleOwner.current.lifecycle

    DisposableEffect(state.isTranslating, light) {
        light.isLoading = state.isTranslating
        // Leaving the screen lets the light go.
        onDispose { light.isLoading = false }
    }

    LightTargetEffect(if (state.isInputFocused) TOP_CENTER else null)

    Screen1Content(
        state = state,
        onAction = { action ->
            when (action) {
                // What dropUnlessResumed does, for a click with an argument.
                is Screen1Action.TranslationClicked ->
                    if (lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED)) {
                        onOpenDetails(action.id)
                    }

                else -> viewModel.onAction(action)
            }
        },
    )
}
