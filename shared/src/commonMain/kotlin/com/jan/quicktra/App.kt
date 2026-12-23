package com.jan.quicktra

import androidx.compose.animation.AnimatedContent
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.jan.quicktra.navigation.MainNavigation
import com.jan.quicktra.navigation.OnboardingNavigation
import com.jan.quicktra.presentation.root.RootState
import com.jan.quicktra.presentation.root.RootViewModel
import com.jan.quicktra.ui.glass.DriftingLightEffect
import com.jan.quicktra.ui.glass.EtchLabPanel
import com.jan.quicktra.ui.glass.GlassScene
import com.jan.quicktra.ui.glass.LightController
import com.jan.quicktra.ui.glass.LightDrift
import com.jan.quicktra.ui.glass.LocalLightController
import com.jan.quicktra.ui.glass.OrbitingLightEffect
import com.jan.quicktra.ui.glass.rememberLightState
import org.koin.compose.viewmodel.koinViewModel

@Composable
fun App(
    viewModel: RootViewModel = koinViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()

    MaterialTheme(colorScheme = darkColorScheme()) {
        Surface(modifier = Modifier.fillMaxSize()) {
            AnimatedContent(targetState = state) { rootState ->
                when (rootState) {
                    // Blank splash while the stored flag is being read.
                    RootState.Loading -> Box(Modifier.fillMaxSize())
                    RootState.Onboarding -> OnboardingNavigation()
                    RootState.Main -> {
                        val light = rememberLightState()
                        val controller = remember(light) { LightController(light) }
                        // Only the color drifts. The position is up to the orbit.
                        DriftingLightEffect(controller, LightDrift(area = null))
                        CompositionLocalProvider(LocalLightController provides controller) {
                            Box(Modifier.fillMaxSize()) {
                                GlassScene(light) {
                                    OrbitingLightEffect(controller)
                                    MainNavigation()
                                }
                                // PROTOTYPE
                                EtchLabPanel(Modifier.align(Alignment.BottomCenter))
                            }
                        }
                    }
                }
            }
        }
    }
}
