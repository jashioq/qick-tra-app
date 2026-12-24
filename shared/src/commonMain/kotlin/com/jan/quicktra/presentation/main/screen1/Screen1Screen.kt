package com.jan.quicktra.presentation.main.screen1

import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.jan.quicktra.ui.glass.LocalGlassScene
import org.koin.compose.viewmodel.koinViewModel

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

    Screen1Content(
        state = state,
        onAction = viewModel::onAction,
    )
}
