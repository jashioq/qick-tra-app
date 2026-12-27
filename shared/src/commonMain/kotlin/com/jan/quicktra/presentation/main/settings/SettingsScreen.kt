package com.jan.quicktra.presentation.main.settings

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.compose.dropUnlessResumed
import org.koin.compose.viewmodel.koinViewModel

@Composable
fun SettingsScreen(
    onOpenLegal: () -> Unit,
    viewModel: SettingsViewModel = koinViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()

    val openLegal = dropUnlessResumed(block = onOpenLegal)

    SettingsContent(
        state = state,
        onAction = { action ->
            if (action == SettingsAction.LegalClicked) openLegal() else viewModel.onAction(action)
        },
    )
}
