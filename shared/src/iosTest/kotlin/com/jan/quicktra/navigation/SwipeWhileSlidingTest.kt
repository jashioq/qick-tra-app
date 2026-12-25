package com.jan.quicktra.navigation

import androidx.compose.animation.AnimatedContentTransitionScope.SlideDirection
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.ui.ImageComposeScene
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.input.pointer.PointerType
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.unit.Density
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.LifecycleRegistry
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.navigation3.runtime.NavEntry
import androidx.navigation3.runtime.rememberSaveableStateHolderNavEntryDecorator
import androidx.navigation3.ui.NavDisplay
import androidx.navigationevent.DirectNavigationEventInput
import androidx.navigationevent.NavigationEvent
import androidx.navigationevent.NavigationEventDispatcher
import androidx.navigationevent.NavigationEventDispatcherOwner
import androidx.navigationevent.compose.LocalNavigationEventDispatcherOwner
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/** Nothing on two screens that slide can be swiped, or two animations would fight over it. */
class SwipeWhileSlidingTest {

    private val lifecycleOwner = object : LifecycleOwner {
        override val lifecycle = LifecycleRegistry.createUnsafe(this)
            .apply { currentState = Lifecycle.State.RESUMED }
    }
    private val owner = object : NavigationEventDispatcherOwner {
        override val navigationEventDispatcher = NavigationEventDispatcher()
    }
    private val backStack = mutableStateListOf(HOME)
    private var detailsX = Float.NaN
    private val pagesX = mutableMapOf<Int, Float>()
    private var time = 0L

    private val scene = ImageComposeScene(200, 200, Density(1f)) {
        CompositionLocalProvider(
            LocalLifecycleOwner provides lifecycleOwner,
            LocalNavigationEventDispatcherOwner provides owner,
        ) {
            NavDisplay(
                backStack = backStack,
                onBack = { backStack.removeLastOrNull() },
                entryDecorators = listOf(
                    rememberSaveableStateHolderNavEntryDecorator(),
                    rememberTouchAfterArrivalNavEntryDecorator(),
                ),
                transitionSpec = {
                    slideIntoContainer(SlideDirection.Start, tween(SLIDE_MILLIS)) togetherWith
                        slideOutOfContainer(SlideDirection.Start, tween(SLIDE_MILLIS))
                },
                predictivePopTransitionSpec = {
                    slideIntoContainer(SlideDirection.Right, tween(SLIDE_MILLIS, easing = LinearEasing)) togetherWith
                        slideOutOfContainer(SlideDirection.Right, tween(SLIDE_MILLIS, easing = LinearEasing))
                },
            ) { key ->
                NavEntry(key) {
                    if (key == HOME) {
                        HorizontalPager(rememberPagerState(2) { 3 }, beyondViewportPageCount = 2) { page ->
                            Box(Modifier.fillMaxSize().onGloballyPositioned { pagesX[page] = it.positionInRoot().x })
                        }
                    } else {
                        Box(
                            Modifier.fillMaxSize()
                                .onGloballyPositioned { detailsX = it.positionInRoot().x }
                                .swipeToGoBack(),
                        )
                    }
                }
            }
        }
    }

    @AfterTest
    fun close() = scene.close()

    private fun frames(count: Int) = repeat(count) {
        scene.render(time)
        time += 16_000_000L
    }

    private fun send(type: PointerEventType, x: Float) {
        scene.sendPointerEvent(type, Offset(x, 100f), type = PointerType.Touch, timeMillis = time / 1_000_000)
        frames(1)
    }

    /** Opens the details, and stops when they are about halfway in. */
    private fun openHalfway() {
        frames(5)
        backStack.add(DETAILS)
        while (detailsX.isNaN() || detailsX > 120f) frames(1)
    }

    private fun settle() = frames(80)

    @Test
    fun aSwipeWhileItComesInDoesNothing() {
        openHalfway()
        send(PointerEventType.Press, 130f)
        val positions = mutableListOf(detailsX)
        // Goes on until long after the screen has arrived.
        repeat(50) {
            send(PointerEventType.Move, 130f + minOf(it * 3f, 60f))
            positions += detailsX
        }
        send(PointerEventType.Release, 190f)
        settle()
        assertTrue(positions.zipWithNext().all { (a, b) -> b <= a + 0.5f }, "went back: $positions")
        assertEquals(listOf(HOME, DETAILS), backStack.toList())
        assertEquals(0f, detailsX)
    }

    @Test
    fun aSwipeOnTheScreenThatLeavesDoesNotTurnItsPages() {
        openHalfway()
        val x = detailsX - 95f
        send(PointerEventType.Press, x)
        repeat(10) { send(PointerEventType.Move, x + it * 9f) }
        send(PointerEventType.Release, x + 81f)
        settle()
        backStack.removeLast()
        settle()
        assertEquals(mapOf(0 to -400f, 1 to -200f, 2 to 0f), pagesX.toMap())
        // It works again once it is back.
        send(PointerEventType.Press, 40f)
        repeat(13) { send(PointerEventType.Move, 40f + it * 10f) }
        send(PointerEventType.Release, 160f)
        settle()
        assertEquals(0f, pagesX[1])
    }

    @Test
    fun neitherDoesTheSwipeOfTheSystem() {
        val system = DirectNavigationEventInput()
        owner.navigationEventDispatcher.addInput(system)
        openHalfway()
        system.backStarted(NavigationEvent(NavigationEvent.EDGE_LEFT, progress = 0f))
        repeat(10) {
            system.backProgressed(NavigationEvent(NavigationEvent.EDGE_LEFT, progress = it / 20f))
            frames(1)
        }
        system.backCompleted()
        settle()
        assertEquals(listOf(HOME, DETAILS), backStack.toList())
        assertEquals(0f, detailsX)
    }

    @Test
    fun onceItIsThereASwipeTakesItBack() {
        openHalfway()
        settle()
        send(PointerEventType.Press, 40f)
        repeat(15) { send(PointerEventType.Move, 40f + it * 10f) }
        frames(2)
        // As far as the finger, but for the touch slop.
        assertTrue(detailsX in 105f..140f, "at $detailsX")
        send(PointerEventType.Release, 180f)
        settle()
        assertEquals(listOf(HOME), backStack.toList())
    }

    private companion object {
        const val HOME = "home"
        const val DETAILS = "details"
        const val SLIDE_MILLIS = 600
    }
}
