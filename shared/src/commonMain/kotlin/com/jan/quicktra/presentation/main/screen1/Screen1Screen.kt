package com.jan.quicktra.presentation.main.screen1

import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.geometry.Offset
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.jan.quicktra.ui.glass.LocalGlassScene
import org.koin.compose.viewmodel.koinViewModel

// Where the light goes while the keyboard is open, right above the bar.
private val TOP_CENTER = Offset(0.5f, 0f)

@Composable
fun Screen1Screen(
    viewModel: Screen1ViewModel = koinViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val light = LocalGlassScene.current.light

    DisposableEffect(state.isTranslating, light) {
        light.isLoading = state.isTranslating
        // Leaving the screen lets the light go.
        onDispose { light.isLoading = false }
    }

    DisposableEffect(state.isInputFocused, light) {
        light.target = if (state.isInputFocused) TOP_CENTER else null
        onDispose { light.target = null }
    }

    Screen1Content(
        state = state,
        onAction = viewModel::onAction,
    )
}
