package com.jan.quicktra.navigation

import androidx.compose.animation.AnimatedContentTransitionScope.SlideDirection
import androidx.compose.animation.core.LinearEasing
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.viewmodel.navigation3.rememberViewModelStoreNavEntryDecorator
import androidx.navigation3.runtime.entryProvider
import androidx.navigation3.runtime.rememberNavBackStack
import androidx.navigation3.runtime.rememberSaveableStateHolderNavEntryDecorator
import androidx.navigation3.runtime.result.rememberResultEventBusNavEntryDecorator
import androidx.navigation3.ui.NavDisplay
import androidx.navigationevent.NavigationEvent
import com.jan.quicktra.domain.analytics.Screen
import com.jan.quicktra.presentation.main.details.DetailsScreen
import com.jan.quicktra.presentation.main.home.HomeScreen
import com.jan.quicktra.presentation.main.legal.LegalScreen
import com.jan.quicktra.presentation.main.screen2.Screen2Screen
import com.jan.quicktra.presentation.main.worddetails.WordDetailsScreen

/** The screens after the onboarding. They have no background of their own, see [RootNavigation]. */
@Composable
fun MainNavigation(modifier: Modifier = Modifier) {
    val backStack = rememberNavBackStack(navConfig, Route.Home)
    // Outside the home screen, which isn't there while details are shown.
    var homePage by rememberSaveable { mutableStateOf(Screen.Translate) }

    TrackScreen(
        when (backStack.lastOrNull()) {
            is Route.Details -> Screen.TranslationDetails
            is Route.WordDetails -> Screen.WordDetails
            is Route.Legal -> Screen.Legal
            is Route.Screen2 -> Screen.Screen2
            else -> homePage
        },
    )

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
        transitionSpec = { slide(SlideDirection.Start) },
        popTransitionSpec = { slide(SlideDirection.End) },
        // Follows the finger, so it has to be linear.
        predictivePopTransitionSpec = { edge ->
            val fromLeft = edge != NavigationEvent.EDGE_RIGHT
            slide(if (fromLeft) SlideDirection.Right else SlideDirection.Left, LinearEasing)
        },
        entryProvider = entryProvider {
            entry<Route.Home> { route ->
                HomeScreen(
                    onOpenDetails = { id ->
                        // A second tap can come before this screen starts to leave.
                        if (backStack.lastOrNull() == route) backStack.add(Route.Details(id))
                    },
                    onOpenWord = { word ->
                        if (backStack.lastOrNull() == route) backStack.add(Route.WordDetails(word))
                    },
                    onOpenLegal = {
                        if (backStack.lastOrNull() == route) backStack.add(Route.Legal)
                    },
                    onPageShown = { page -> homePage = page },
                )
            }
            entry<Route.Details> { route ->
                DetailsScreen(
                    translationId = route.translationId,
                    onBack = { if (backStack.lastOrNull() == route) backStack.removeLastOrNull() },
                )
            }
            entry<Route.WordDetails> { route ->
                WordDetailsScreen(
                    word = route.word,
                    onBack = { if (backStack.lastOrNull() == route) backStack.removeLastOrNull() },
                )
            }
            entry<Route.Legal> { route ->
                LegalScreen(onBack = { if (backStack.lastOrNull() == route) backStack.removeLastOrNull() })
            }
            entry<Route.Screen2> { route ->
                Screen2Screen(text = route.text)
            }
        },
    )
}
