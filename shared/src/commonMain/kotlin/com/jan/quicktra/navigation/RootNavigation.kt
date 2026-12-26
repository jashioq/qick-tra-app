package com.jan.quicktra.navigation

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedContentTransitionScope.SlideDirection
import androidx.compose.animation.EnterExitState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.jan.quicktra.ui.glass.FrostedBackground

/**
 * The onboarding, and once that is finished the main screens, which come up from below. If it is reset,
 * the onboarding comes back from above. All screens of the app slide over one frosted sheet, which stays
 * where it is, just like its light.
 */
@Composable
fun RootNavigation(isOnboardingFinished: Boolean, modifier: Modifier = Modifier) {
    Box(modifier.fillMaxSize()) {
        FrostedBackground()
        // Whichever is first is just there. Only a change slides.
        AnimatedContent(
            targetState = isOnboardingFinished,
            transitionSpec = { slide(if (targetState) SlideDirection.Up else SlideDirection.Down) },
        ) { isFinished ->
            val slide = transition
            Box(
                Modifier.fillMaxSize().touchableAfterArrival(slide) {
                    slide.currentState == EnterExitState.Visible && slide.targetState == EnterExitState.Visible
                },
            ) {
                if (isFinished) MainNavigation() else OnboardingNavigation()
            }
        }
    }
}
