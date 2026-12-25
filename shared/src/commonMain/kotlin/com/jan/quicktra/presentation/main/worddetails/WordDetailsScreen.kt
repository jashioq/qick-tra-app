package com.jan.quicktra.presentation.main.worddetails

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.compose.dropUnlessResumed
import com.jan.quicktra.presentation.main.LIGHT_IN_CENTER
import com.jan.quicktra.ui.glass.LightTargetEffect
import com.jan.quicktra.ui.glass.TiltingLightEffect
import org.koin.compose.viewmodel.koinViewModel
import org.koin.core.parameter.parametersOf

@Composable
fun WordDetailsScreen(
    word: String,
    onBack: () -> Unit,
    viewModel: WordDetailsViewModel = koinViewModel { parametersOf(word) },
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val goBack = dropUnlessResumed(block = onBack)

    LightTargetEffect(LIGHT_IN_CENTER)
    TiltingLightEffect()

    WordDetailsContent(
        state = state,
        onAction = { action ->
            when (action) {
                WordDetailsAction.BackClicked -> goBack()
            }
        },
    )
}
