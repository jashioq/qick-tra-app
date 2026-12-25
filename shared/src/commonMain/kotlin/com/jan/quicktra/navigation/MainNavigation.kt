package com.jan.quicktra.navigation

import androidx.compose.animation.AnimatedContentTransitionScope
import androidx.compose.animation.AnimatedContentTransitionScope.SlideDirection
import androidx.compose.animation.ContentTransform
import androidx.compose.animation.core.EaseInOut
import androidx.compose.animation.core.Easing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.lifecycle.viewmodel.navigation3.rememberViewModelStoreNavEntryDecorator
import androidx.navigation3.runtime.entryProvider
import androidx.navigation3.runtime.rememberNavBackStack
import androidx.navigation3.runtime.rememberSaveableStateHolderNavEntryDecorator
import androidx.navigation3.runtime.result.rememberResultEventBusNavEntryDecorator
import androidx.navigation3.ui.NavDisplay
import androidx.navigationevent.NavigationEvent
import com.jan.quicktra.presentation.main.details.DetailsScreen
import com.jan.quicktra.presentation.main.home.HomeScreen
import com.jan.quicktra.presentation.main.screen2.Screen2Screen
import com.jan.quicktra.presentation.main.worddetails.WordDetailsScreen
import com.jan.quicktra.ui.glass.FrostedBackground

private const val SLIDE_MILLIS = 600

/** The screens slide over one frosted sheet, which stays where it is, just like its light. */
@Composable
fun MainNavigation(modifier: Modifier = Modifier) {
    val backStack = rememberNavBackStack(navConfig, Route.Home)

    Box(modifier) {
        FrostedBackground()
        NavDisplay(
            backStack = backStack,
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
                entry<Route.Screen2> { route ->
                    Screen2Screen(text = route.text)
                }
            },
        )
    }
}

/** Both screens move by the full width, like one wide sheet. */
private fun AnimatedContentTransitionScope<*>.slide(
    towards: SlideDirection,
    easing: Easing = EaseInOut,
): ContentTransform {
    return slideIntoContainer(towards, tween(SLIDE_MILLIS, easing = easing)) togetherWith
        slideOutOfContainer(towards, tween(SLIDE_MILLIS, easing = easing))
}
