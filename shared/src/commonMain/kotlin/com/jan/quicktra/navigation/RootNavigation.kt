package com.jan.quicktra.navigation

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedContentTransitionScope.SlideDirection
import androidx.compose.animation.EnterExitState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.jan.quicktra.presentation.root.RootState
import com.jan.quicktra.presentation.update.UpdateScreen
import com.jan.quicktra.ui.glass.FrostedBackground

/**
 * The onboarding, and once that is finished the main screens, which come up from below. If it is reset,
 * the onboarding comes back from above. If the app has to be updated, there is only the update screen. That
 * is not a route, so there is nothing to go back to. All screens of the app slide over one frosted sheet, which stays
 * where it is, just like its light.
 */
@Composable
fun RootNavigation(state: RootState, onUpdatePutOff: () -> Unit, modifier: Modifier = Modifier) {
    Box(modifier.fillMaxSize()) {
        FrostedBackground()
        // Whichever is first is just there. Only a change slides.
        AnimatedContent(
            targetState = state,
            transitionSpec = { slide(if (targetState.level > initialState.level) SlideDirection.Up else SlideDirection.Down) },
            // Only a button goes away when an update starts to be forced.
            contentKey = { it.level },
        ) { shown ->
            val slide = transition
            Box(
                Modifier.fillMaxSize().touchableAfterArrival(slide) {
                    slide.currentState == EnterExitState.Visible && slide.targetState == EnterExitState.Visible
                },
            ) {
                when (shown) {
                    // `App` waits until it is over.
                    RootState.Loading -> Unit
                    RootState.Onboarding -> OnboardingNavigation()
                    RootState.Main -> MainNavigation()
                    is RootState.Update -> UpdateScreen(
                        header = shown.header,
                        details = shown.details,
                        onPutOff = onUpdatePutOff.takeUnless { shown.isForced },
                    )
                }
            }
        }
    }
}
