package com.jan.quicktra.presentation.main

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.pager.PagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.util.lerp
import com.jan.quicktra.ui.glass.glassPlate
import kotlin.math.abs
import org.jetbrains.compose.resources.stringResource
import quicktra.shared.generated.resources.Res
import quicktra.shared.generated.resources.page_dots

private val DOT_SIZE = 8.dp
private val DOT_GAP = 9.dp
private val DOTS_PADDING = 10.dp
private const val OTHER_PAGE_ALPHA = 0.3f

internal val PAGE_DOTS_HEIGHT = DOT_SIZE + DOTS_PADDING * 2

/** One dot per page, as on the home screen of the phone. The bright one follows a swipe. */
@Composable
internal fun PageDots(pagerState: PagerState, modifier: Modifier = Modifier) {
    val label = stringResource(Res.string.page_dots, pagerState.currentPage + 1, pagerState.pageCount)
    Row(
        modifier = modifier
            .glassPlate()
            .padding(horizontal = DOTS_PADDING * 1.4f, vertical = DOTS_PADDING)
            .clearAndSetSemantics { contentDescription = label },
        horizontalArrangement = Arrangement.spacedBy(DOT_GAP),
    ) {
        repeat(pagerState.pageCount) { page ->
            Box(
                Modifier
                    .size(DOT_SIZE)
                    .graphicsLayer {
                        val distance = abs(pagerState.currentPage + pagerState.currentPageOffsetFraction - page)
                        alpha = lerp(1f, OTHER_PAGE_ALPHA, distance.coerceAtMost(1f))
                    }
                    .background(Color.White, CircleShape),
            )
        }
    }
}

/** Below the dots of the home screen. They stay there when the keyboard opens, and it covers them. */
@Composable
internal fun pageDotsBottom(): Dp =
    maxOf(WindowInsets.systemBars.asPaddingValues().calculateBottomPadding(), EDGE_PADDING)
