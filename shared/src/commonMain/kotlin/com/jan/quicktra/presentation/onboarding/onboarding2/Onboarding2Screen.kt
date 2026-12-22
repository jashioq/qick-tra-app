package com.jan.quicktra.presentation.onboarding.onboarding2

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import org.koin.compose.viewmodel.koinViewModel

@Composable
fun Onboarding2Screen(
    viewModel: Onboarding2ViewModel = koinViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()

    Onboarding2Content(state = state, onAction = viewModel::onAction)
}
