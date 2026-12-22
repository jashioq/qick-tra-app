package com.jan.quicktra.navigation

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.lifecycle.viewmodel.navigation3.rememberViewModelStoreNavEntryDecorator
import androidx.navigation3.runtime.entryProvider
import androidx.navigation3.runtime.rememberNavBackStack
import androidx.navigation3.runtime.rememberSaveableStateHolderNavEntryDecorator
import androidx.navigation3.runtime.result.rememberResultEventBusNavEntryDecorator
import androidx.navigation3.ui.NavDisplay
import com.jan.quicktra.presentation.onboarding.onboarding1.Onboarding1Screen
import com.jan.quicktra.presentation.onboarding.onboarding2.Onboarding2Screen

@Composable
fun OnboardingNavigation(modifier: Modifier = Modifier) {
    val backStack = rememberNavBackStack(navConfig, Route.Onboarding1)

    NavDisplay(
        backStack = backStack,
        modifier = modifier,
        onBack = { backStack.removeLastOrNull() },
        entryDecorators = listOf(
            rememberSaveableStateHolderNavEntryDecorator(),
            rememberViewModelStoreNavEntryDecorator(),
            rememberResultEventBusNavEntryDecorator(),
        ),
        entryProvider = entryProvider {
            entry<Route.Onboarding1> {
                Onboarding1Screen(onNext = { backStack.add(Route.Onboarding2) })
            }
            entry<Route.Onboarding2> {
                Onboarding2Screen()
            }
        },
    )
}
