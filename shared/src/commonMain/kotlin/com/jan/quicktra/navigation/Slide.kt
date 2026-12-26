package com.jan.quicktra.navigation

import androidx.compose.animation.AnimatedContentTransitionScope
import androidx.compose.animation.AnimatedContentTransitionScope.SlideDirection
import androidx.compose.animation.ContentTransform
import androidx.compose.animation.core.EaseInOut
import androidx.compose.animation.core.Easing
import androidx.compose.animation.core.tween
import androidx.compose.animation.togetherWith

private const val SLIDE_MILLIS = 600

// The screens are taller than wide, so at the same speed it takes longer.
private const val VERTICAL_SLIDE_MILLIS = 900

/** Both screens move by the full width or height, like one big sheet. */
internal fun AnimatedContentTransitionScope<*>.slide(
    towards: SlideDirection,
    easing: Easing = EaseInOut,
): ContentTransform {
    val isVertical = towards == SlideDirection.Up || towards == SlideDirection.Down
    val millis = if (isVertical) VERTICAL_SLIDE_MILLIS else SLIDE_MILLIS
    return slideIntoContainer(towards, tween(millis, easing = easing)) togetherWith
        slideOutOfContainer(towards, tween(millis, easing = easing))
}
