package com.jan.quicktra.presentation.main.details

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.geometry.Offset
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.compose.dropUnlessResumed
import com.jan.quicktra.ui.glass.LightTargetEffect
import com.jan.quicktra.ui.glass.TiltingLightEffect
import org.koin.compose.viewmodel.koinViewModel
import org.koin.core.parameter.parametersOf

private val CENTER = Offset(0.5f, 0.5f)

@Composable
fun DetailsScreen(
    translationId: Long,
    onBack: () -> Unit,
    viewModel: DetailsViewModel = koinViewModel { parametersOf(translationId) },
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val goBack = dropUnlessResumed(block = onBack)
    // There is no way to undo it, so a tap meant for the screen before must not get here.
    val delete = dropUnlessResumed { viewModel.onAction(DetailsAction.DeleteClicked) }

    LaunchedEffect(state.navigation) {
        when (state.navigation) {
            DetailsNavigation.Back -> {
                onBack()
                viewModel.onAction(DetailsAction.NavigationHandled)
            }

            null -> Unit
        }
    }

    LightTargetEffect(CENTER)
    TiltingLightEffect()

    DetailsContent(
        state = state,
        onAction = { action ->
            when (action) {
                DetailsAction.BackClicked -> goBack()
                DetailsAction.DeleteClicked -> delete()
                else -> viewModel.onAction(action)
            }
        },
    )
}
