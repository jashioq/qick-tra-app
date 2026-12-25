package com.jan.quicktra.presentation.main.home

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalFocusManager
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
 * brings in the next one. Has no state of its own but which of them it shows.
 */
@Composable
fun HomeScreen(
    onOpenDetails: (translationId: Long) -> Unit,
    onOpenWord: (word: String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val pagerState = rememberPagerState(initialPage = SCREEN1_PAGE) { PAGE_COUNT }
    val focusManager = LocalFocusManager.current

    // Closes the keyboard, which belongs to the page that is being left.
    LaunchedEffect(pagerState.isScrollInProgress) {
        if (pagerState.isScrollInProgress) focusManager.clearFocus()
    }

    HorizontalPager(
        state = pagerState,
        modifier = modifier.fillMaxSize(),
        // All are always there: a page that is made only once it is swiped to makes the swipe stutter.
        beyondViewportPageCount = PAGE_COUNT - 1,
    ) { page ->
        when (page) {
            SETTINGS_PAGE -> SettingsScreen()
            WORDS_PAGE -> WordsScreen(onOpenWord)
            else -> Screen1Screen(onOpenDetails)
        }
    }
}
