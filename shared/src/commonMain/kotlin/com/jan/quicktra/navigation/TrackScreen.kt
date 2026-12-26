package com.jan.quicktra.navigation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import com.jan.quicktra.domain.analytics.Screen
import com.jan.quicktra.domain.analytics.ScreenTracker
import org.koin.compose.koinInject

/**
 * Reports what is on the screen. Called where that is decided, and not by the screens: those that slide away
 * are still there for a moment, and the pages of the home screen always are.
 */
@Composable
internal fun TrackScreen(screen: Screen, tracker: ScreenTracker = koinInject()) =
    LaunchedEffect(screen, tracker) { tracker.onScreenShown(screen) }
