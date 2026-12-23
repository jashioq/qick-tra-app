package com.jan.quicktra.presentation.main.screen1

import androidx.compose.animation.core.VectorConverter
import androidx.compose.animation.core.animate
import androidx.compose.animation.core.tween
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.unit.Dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.jan.quicktra.ui.glass.DEFAULT_RADIUS
import com.jan.quicktra.ui.glass.LocalLightController
import kotlinx.coroutines.launch
import org.koin.compose.viewmodel.koinViewModel

private const val NORMAL_BRIGHTNESS = 1f
// The sheet gets no brighter above 2.5. A click stays below that and makes the light reach further.
private const val CLICK_BRIGHTNESS = 1.8f
private val CLICK_RADIUS = DEFAULT_RADIUS * 1.35f
private const val BRIGHTEN_MILLIS = 300
private const val DIM_MILLIS = 1_500

@Composable
fun Screen1Screen(
    viewModel: Screen1ViewModel = koinViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val light = LocalLightController.current
    val scope = rememberCoroutineScope()

    LaunchedEffect(state.isLightBright, light) {
        val bright = state.isLightBright
        val millis = if (bright) BRIGHTEN_MILLIS else DIM_MILLIS
        launch {
            animate(
                initialValue = light.brightness,
                targetValue = if (bright) CLICK_BRIGHTNESS else NORMAL_BRIGHTNESS,
                animationSpec = tween(millis),
            ) { value, _ -> light.brightness = value }
        }
        animate(
            typeConverter = Dp.VectorConverter,
            initialValue = light.radius,
            targetValue = if (bright) CLICK_RADIUS else DEFAULT_RADIUS,
            animationSpec = tween(millis),
        ) { value, _ -> light.radius = value }
    }

    Screen1Content(
        state = state,
        onAction = { action ->
            when (action) {
                // Takes over from the glide to where the finger went down.
                is Screen1Action.PlateClicked -> scope.launch { light.moveTo(action.center) }
            }
            viewModel.onAction(action)
        },
    )
}
