package com.jan.quicktra.navigation

import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.navigation3.runtime.NavEntryDecorator

/**
 * Screens that slide in or out can't be touched, neither of the two. A finger that comes down before
 * they have arrived does nothing until it is lifted. Otherwise, a swipe could move the screen itself or
 * turn the pages on it in the middle of the slide, and leave them there.
 */
@Composable
internal fun <T : Any> rememberTouchAfterArrivalNavEntryDecorator(): NavEntryDecorator<T> = remember {
    NavEntryDecorator { entry ->
        // The navigation only resumes a screen once it has arrived.
        val lifecycle = LocalLifecycleOwner.current.lifecycle
        Box(
            Modifier.touchableAfterArrival(lifecycle) {
                lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED)
            },
        ) { entry.Content() }
    }
}

/**
 * The same for anything that slides.
 *
 * @param key what [hasArrived] asks. Another one starts over.
 */
internal fun Modifier.touchableAfterArrival(key: Any, hasArrived: () -> Boolean): Modifier =
    pointerInput(key) {
        awaitEachGesture {
            // Before anything on the screen gets it.
            var event = awaitPointerEvent(PointerEventPass.Initial)
            // A swipe back that has started moves the screen as well, but has to go on.
            if (hasArrived()) return@awaitEachGesture
            while (true) {
                event.changes.forEach { it.consume() }
                if (event.changes.none { it.pressed }) break
                event = awaitPointerEvent(PointerEventPass.Initial)
            }
        }
    }
