package com.jan.quicktra.presentation.onboarding.onboarding1

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.compose.dropUnlessResumed
import org.koin.compose.viewmodel.koinViewModel

@Composable
fun Onboarding1Screen(
    onNext: () -> Unit,
    viewModel: Onboarding1ViewModel = koinViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    // Drops clicks once this screen is no longer resumed. Not a full double tap guard: see README.
    val next = dropUnlessResumed { onNext() }

    Onboarding1Content(
        state = state,
        onAction = { action ->
            when (action) {
                Onboarding1Action.StartClicked -> next()
            }
        },
    )
}
