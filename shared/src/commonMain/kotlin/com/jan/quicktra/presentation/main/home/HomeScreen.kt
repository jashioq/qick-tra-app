package com.jan.quicktra.presentation.main.home

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalFocusManager
import com.jan.quicktra.domain.analytics.Screen
import com.jan.quicktra.presentation.main.PageDots
import com.jan.quicktra.presentation.main.pageDotsBottom
import com.jan.quicktra.presentation.main.screen1.Screen1Screen
import com.jan.quicktra.presentation.main.settings.SettingsScreen
import com.jan.quicktra.presentation.main.words.WordsScreen

// From left to right.
private const val SETTINGS_PAGE = 0
private const val WORDS_PAGE = 1
private const val SCREEN1_PAGE = 2
private const val PAGE_COUNT = 3

/**
 * Screen1, to the left of it all words, and to the left of those the settings. A swipe to the right
 * brings in the next one, and dots at the bottom show that they are there. Has no state of its own but
 * which of them it shows.
 *
 * @param onPageShown gets the page that a swipe ended at, and at first the one it starts with.
 */
@Composable
fun HomeScreen(
    onOpenDetails: (translationId: Long) -> Unit,
    onOpenWord: (word: String) -> Unit,
    onOpenLegal: () -> Unit,
    onPageShown: (Screen) -> Unit,
    modifier: Modifier = Modifier,
) {
    val pagerState = rememberPagerState(initialPage = SCREEN1_PAGE) { PAGE_COUNT }
    val focusManager = LocalFocusManager.current

    // Closes the keyboard, which belongs to the page that is being left.
    LaunchedEffect(pagerState.isScrollInProgress) {
        if (pagerState.isScrollInProgress) focusManager.clearFocus()
    }

    val currentOnPageShown by rememberUpdatedState(onPageShown)
    LaunchedEffect(pagerState) {
        snapshotFlow { pagerState.settledPage }.collect { page ->
            currentOnPageShown(
                when (page) {
                    SETTINGS_PAGE -> Screen.Settings
                    WORDS_PAGE -> Screen.Words
                    else -> Screen.Translate
                },
            )
        }
    }

    Box(modifier.fillMaxSize()) {
        HorizontalPager(
            state = pagerState,
            modifier = Modifier.fillMaxSize(),
            // All are always there: a page that is made only once it is swiped to makes the swipe stutter.
            beyondViewportPageCount = PAGE_COUNT - 1,
        ) { page ->
            when (page) {
                SETTINGS_PAGE -> SettingsScreen(onOpenLegal)
                WORDS_PAGE -> WordsScreen(onOpenWord)
                else -> Screen1Screen(onOpenDetails)
            }
        }
        PageDots(pagerState, Modifier.align(Alignment.BottomCenter).padding(bottom = pageDotsBottom()))
    }
}
