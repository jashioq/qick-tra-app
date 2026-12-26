package com.jan.quicktra.navigation

import androidx.compose.animation.AnimatedContentTransitionScope.SlideDirection
import androidx.compose.animation.core.LinearEasing
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.lifecycle.viewmodel.navigation3.rememberViewModelStoreNavEntryDecorator
import androidx.navigation3.runtime.entryProvider
import androidx.navigation3.runtime.rememberNavBackStack
import androidx.navigation3.runtime.rememberSaveableStateHolderNavEntryDecorator
import androidx.navigation3.runtime.result.rememberResultEventBusNavEntryDecorator
import androidx.navigation3.ui.NavDisplay
import com.jan.quicktra.presentation.onboarding.OnboardingLightEffect
import com.jan.quicktra.presentation.onboarding.onboarding1.Onboarding1Screen
import com.jan.quicktra.presentation.onboarding.onboarding2.Onboarding2Screen

/** One step comes up after the other, with the same light. */
@Composable
fun OnboardingNavigation(modifier: Modifier = Modifier) {
    val backStack = rememberNavBackStack(navConfig, Route.Onboarding1)

    OnboardingLightEffect()

    NavDisplay(
        backStack = backStack,
        modifier = modifier,
        onBack = { backStack.removeLastOrNull() },
        entryDecorators = listOf(
            rememberSaveableStateHolderNavEntryDecorator(),
            rememberViewModelStoreNavEntryDecorator(),
            rememberResultEventBusNavEntryDecorator(),
            rememberTouchAfterArrivalNavEntryDecorator(),
        ),
        transitionSpec = { slide(SlideDirection.Up) },
        popTransitionSpec = { slide(SlideDirection.Down) },
        // Follows the finger, so it has to be linear.
        predictivePopTransitionSpec = { slide(SlideDirection.Down, LinearEasing) },
        entryProvider = entryProvider {
            entry<Route.Onboarding1> { route ->
                Onboarding1Screen(
                    // A second tap can come before this screen starts to leave.
                    onNext = { if (backStack.lastOrNull() == route) backStack.add(Route.Onboarding2) },
                )
            }
            entry<Route.Onboarding2> {
                Onboarding2Screen()
            }
        },
    )
}
