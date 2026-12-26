package com.jan.quicktra

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.LifecycleStartEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.jan.quicktra.navigation.RootNavigation
import com.jan.quicktra.presentation.onboarding.ONBOARDING_LIGHT_START
import com.jan.quicktra.presentation.root.RootState
import com.jan.quicktra.presentation.root.RootViewModel
import com.jan.quicktra.ui.glass.CENTER
import com.jan.quicktra.ui.glass.FlashingLightEffect
import com.jan.quicktra.ui.glass.Frost
import com.jan.quicktra.ui.glass.GlassScene
import com.jan.quicktra.ui.glass.OrbitingLightEffect
import com.jan.quicktra.ui.glass.rememberDaylightColor
import com.jan.quicktra.ui.glass.rememberLightState
import com.jan.quicktra.ui.language.AppLanguage
import org.koin.compose.viewmodel.koinViewModel

@Composable
fun App(
    viewModel: RootViewModel = koinViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val appLanguage by viewModel.appLanguage.collectAsStateWithLifecycle()

    LifecycleStartEffect(viewModel) {
        viewModel.onForeground()
        onStopOrDispose { viewModel.onBackground() }
    }

    val frost = Frost()

    MaterialTheme(colorScheme = darkColorScheme()) {
        Surface(
            modifier = Modifier.fillMaxSize(),
            // Like the launch screen, so that nothing can be seen of the change from one to the other.
            color = frost.color,
            contentColor = MaterialTheme.colorScheme.onSurface,
        ) {
            // Until all is read, texts could be in the wrong language and the screen the wrong one.
            val language = appLanguage ?: return@Surface
            if (state == RootState.Loading) return@Surface

            AppLanguage(language) {
                val daylight = rememberDaylightColor()
                val light = rememberLightState(
                    position = if (state == RootState.Onboarding) ONBOARDING_LIGHT_START else CENTER,
                    color = daylight,
                )
                FlashingLightEffect(light, normalColor = daylight)
                GlassScene(light, frost = frost, lightsUp = true) {
                    OrbitingLightEffect(light)
                    RootNavigation(state, onUpdatePutOff = viewModel::onUpdatePutOff)
                }
            }
        }
    }
}
