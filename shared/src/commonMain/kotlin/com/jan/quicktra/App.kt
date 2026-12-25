package com.jan.quicktra

import androidx.compose.animation.AnimatedContent
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.jan.quicktra.navigation.MainNavigation
import com.jan.quicktra.navigation.OnboardingNavigation
import com.jan.quicktra.presentation.root.RootState
import com.jan.quicktra.presentation.root.RootViewModel
import com.jan.quicktra.ui.glass.FlashingLightEffect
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

    MaterialTheme(colorScheme = darkColorScheme()) {
        Surface(modifier = Modifier.fillMaxSize()) {
            // Without it, texts could show in the wrong language for a moment.
            val language = appLanguage ?: return@Surface
            AppLanguage(language) {
                AnimatedContent(targetState = state) { rootState ->
                    when (rootState) {
                        // Blank splash while the stored flag is being read.
                        RootState.Loading -> Box(Modifier.fillMaxSize())
                        RootState.Onboarding -> OnboardingNavigation()
                        RootState.Main -> {
                            val daylight = rememberDaylightColor()
                            val light = rememberLightState(color = daylight)
                            FlashingLightEffect(light, normalColor = daylight)
                            GlassScene(light) {
                                OrbitingLightEffect(light)
                                MainNavigation()
                            }
                        }
                    }
                }
            }
        }
    }
}
