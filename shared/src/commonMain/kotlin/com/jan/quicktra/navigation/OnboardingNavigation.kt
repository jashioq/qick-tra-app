package com.jan.quicktra.navigation

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.lifecycle.viewmodel.navigation3.rememberViewModelStoreNavEntryDecorator
import androidx.navigation3.runtime.entryProvider
import androidx.navigation3.runtime.rememberNavBackStack
import androidx.navigation3.runtime.rememberSaveableStateHolderNavEntryDecorator
import androidx.navigation3.ui.NavDisplay
import com.jan.quicktra.domain.analytics.Screen
import com.jan.quicktra.presentation.onboarding.OnboardingLightEffect
import com.jan.quicktra.presentation.onboarding.OnboardingScreen

/**
 * Only a single screen. It is still in a [NavDisplay], so that its ViewModel goes away with it: if the
 * onboarding is reset, it starts over.
 */
@Composable
fun OnboardingNavigation(modifier: Modifier = Modifier) {
    val backStack = rememberNavBackStack(navConfig, Route.Onboarding)

    TrackScreen(Screen.Onboarding)
    OnboardingLightEffect()

    NavDisplay(
        backStack = backStack,
        modifier = modifier,
        onBack = { backStack.removeLastOrNull() },
        entryDecorators = listOf(
            rememberSaveableStateHolderNavEntryDecorator(),
            rememberViewModelStoreNavEntryDecorator(),
        ),
        entryProvider = entryProvider {
            entry<Route.Onboarding> { OnboardingScreen() }
        },
    )
}
