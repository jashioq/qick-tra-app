package com.jan.quicktra.presentation.main.details

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.compose.dropUnlessResumed
import com.jan.quicktra.presentation.main.LIGHT_IN_CENTER
import com.jan.quicktra.ui.glass.LightTargetEffect
import com.jan.quicktra.ui.glass.TiltingLightEffect
import org.koin.compose.viewmodel.koinViewModel
import org.koin.core.parameter.parametersOf

@Composable
fun DetailsScreen(
    translationId: Long,
    onBack: () -> Unit,
    viewModel: DetailsViewModel = koinViewModel { parametersOf(translationId) },
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val goBack = dropUnlessResumed(block = onBack)
    // There is no way to undo it, so a tap meant for the screen before must not get here.
    val delete = dropUnlessResumed { viewModel.onAction(DetailsAction.DeleteConfirmed) }

    LaunchedEffect(state.navigation) {
        when (state.navigation) {
            DetailsNavigation.Back -> {
                onBack()
                viewModel.onAction(DetailsAction.NavigationHandled)
            }

            null -> Unit
        }
    }

    LightTargetEffect(LIGHT_IN_CENTER)
    TiltingLightEffect()

    DetailsContent(
        state = state,
        onAction = { action ->
            when (action) {
                DetailsAction.BackClicked -> goBack()
                DetailsAction.DeleteConfirmed -> delete()
                else -> viewModel.onAction(action)
            }
        },
    )
}
