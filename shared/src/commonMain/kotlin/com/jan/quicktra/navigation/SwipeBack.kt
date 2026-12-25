package com.jan.quicktra.navigation

import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.awaitHorizontalTouchSlopOrCancellation
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.pointer.AwaitPointerEventScope
import androidx.compose.ui.input.pointer.PointerInputChange
import androidx.compose.ui.input.pointer.changedToUp
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.util.VelocityTracker
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.onPlaced
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.currentStateAsState
import androidx.navigationevent.DirectNavigationEventInput
import androidx.navigationevent.NavigationEvent
import androidx.navigationevent.NavigationEventInfo
import androidx.navigationevent.compose.LocalNavigationEventDispatcherOwner
import androidx.navigationevent.compose.NavigationBackHandler
import androidx.navigationevent.compose.rememberNavigationEventState

/** How far it has to be dragged to go back, as a share of the width, unless it is flicked. */
private const val FAR_ENOUGH = 0.3f

/** Per second. */
private val FLICK = 100.dp
private val FLICK_BACK = 10.dp

/**
 * A swipe to the right goes back, wherever it starts, and the screen follows the finger. The system
 * only does that for a swipe from the edge of the screen. Nothing happens where there is no way back.
 *
 * While the screen still slides, neither of the two does anything: the slide and the finger would both
 * move it.
 */
@Composable
internal fun Modifier.swipeToGoBack(): Modifier {
    val dispatcher = LocalNavigationEventDispatcherOwner.current?.navigationEventDispatcher ?: return this
    // The navigation only resumes a screen once it has arrived.
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    val state by lifecycle.currentStateAsState()
    // Comes before the one of the navigation. A swipe that has started stays with that, though.
    NavigationBackHandler(
        state = rememberNavigationEventState(NavigationEventInfo.None),
        isBackEnabled = !state.isAtLeast(Lifecycle.State.RESUMED),
        onBackCompleted = {},
    )

    val swipe = remember(dispatcher) { BackSwipe() }
    DisposableEffect(dispatcher, swipe) {
        dispatcher.addInput(swipe.input)
        onDispose {
            swipe.end(goesBack = false)
            dispatcher.removeInput(swipe.input)
        }
    }
    return this
        .onPlaced { swipe.coordinates = it }
        .pointerInput(swipe, lifecycle) {
            awaitEachGesture { follow(swipe) { lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED) } }
        }
}

/** Takes the [swipe] along with a finger, if that goes to the right and the screen [isSettled] by then. */
private suspend fun AwaitPointerEventScope.follow(swipe: BackSwipe, isSettled: () -> Boolean) {
    val down = awaitFirstDown(requireUnconsumed = false)
    val start = awaitHorizontalTouchSlopOrCancellation(down.id) { change, _ ->
        if (change.position.x > down.position.x && isSettled()) change.consume()
    } ?: return

    val from = swipe.fingerAt(start)
    val velocityTracker = VelocityTracker()
    var isLetGo = false
    while (!isLetGo) {
        val change = awaitPointerEvent().changes.firstOrNull { it.id == start.id }
        // Someone else has it now, such as the system.
        if (change == null || change.isConsumed) break
        val finger = swipe.fingerAt(change)
        // Also when it holds still or lets go, or it would seem to be as fast as when it last moved.
        velocityTracker.addPosition(change.uptimeMillis, Offset(finger, 0f))
        isLetGo = change.changedToUp()
        swipe.moveTo(finger - from)
        change.consume()
    }
    val velocity = velocityTracker.calculateVelocity().x
    swipe.end(
        goesBack = isLetGo &&
            (velocity > FLICK.toPx() || swipe.progress > FAR_ENOUGH && velocity > -FLICK_BACK.toPx()),
    )
}

/** Tells the navigation about a swipe in the same way as the system does about its own. */
private class BackSwipe {
    val input = DirectNavigationEventInput()

    /** Of the screen that is swiped. */
    var coordinates: LayoutCoordinates? = null

    /** As a share of the width. */
    var progress = 0f
        private set
    private var isGoing = false

    /** From the left of the window. The screen moves along, so on that the finger hardly moves at all. */
    fun fingerAt(change: PointerInputChange): Float =
        coordinates?.takeIf { it.isAttached }?.localToRoot(change.position)?.x ?: change.position.x

    fun moveTo(distance: Float) {
        val width = coordinates?.size?.width ?: return
        progress = (distance / width).coerceIn(0f, 1f)
        val event = NavigationEvent(swipeEdge = NavigationEvent.EDGE_LEFT, progress = progress)
        if (isGoing) input.backProgressed(event) else input.backStarted(event)
        isGoing = true
    }

    fun end(goesBack: Boolean) {
        if (!isGoing) return
        isGoing = false
        if (goesBack) input.backCompleted() else input.backCancelled()
    }
}
