package com.jan.quicktra.navigation

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.ImageComposeScene
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.input.pointer.PointerType
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.LifecycleRegistry
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.navigationevent.NavigationEventDispatcher
import androidx.navigationevent.NavigationEventDispatcherOwner
import androidx.navigationevent.NavigationEventInfo
import androidx.navigationevent.NavigationEventTransitionState
import androidx.navigationevent.compose.LocalNavigationEventDispatcherOwner
import androidx.navigationevent.compose.NavigationBackHandler
import androidx.navigationevent.compose.NavigationEventState
import androidx.navigationevent.compose.rememberNavigationEventState
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class SwipeBackTest {

    private val lifecycleOwner = object : LifecycleOwner {
        override val lifecycle = LifecycleRegistry.createUnsafe(this)
            .apply { currentState = Lifecycle.State.RESUMED }
    }
    private val owner = object : NavigationEventDispatcherOwner {
        override val navigationEventDispatcher = NavigationEventDispatcher()
    }
    private lateinit var navigation: NavigationEventState<NavigationEventInfo>
    private var completed = 0
    private var cancelled = 0
    private var time = 0L

    private val scene = ImageComposeScene(200, 200, Density(1f)) {
        CompositionLocalProvider(
            LocalLifecycleOwner provides lifecycleOwner,
            LocalNavigationEventDispatcherOwner provides owner,
        ) {
            navigation = rememberNavigationEventState(NavigationEventInfo.None)
            NavigationBackHandler(
                state = navigation,
                onBackCancelled = { cancelled++ },
                onBackCompleted = { completed++ },
            )
            Box(Modifier.fillMaxSize().swipeToGoBack()) {
                Box(Modifier.verticalScroll(rememberScrollState())) { Spacer(Modifier.height(900.dp)) }
            }
        }
    }

    @AfterTest
    fun close() = scene.close()

    private fun send(type: PointerEventType, position: Offset) {
        scene.sendPointerEvent(type, position, type = PointerType.Touch, timeMillis = time / 1_000_000)
        scene.render(time)
        time += 16_000_000L
    }

    /** From the middle of the screen, and holds still at the end, so that it isn't a flick. */
    private fun drag(by: Offset, letGo: Boolean = true, holds: Boolean = true) {
        val start = Offset(80f, 100f)
        scene.render(time)
        send(PointerEventType.Press, start)
        repeat(10) { send(PointerEventType.Move, start + by * ((it + 1) / 10f)) }
        if (holds) repeat(10) { send(PointerEventType.Move, start + by) }
        if (letGo) send(PointerEventType.Release, start + by)
    }

    private val progress: Float?
        get() = (navigation.transitionState as? NavigationEventTransitionState.InProgress)?.latestEvent?.progress

    @Test
    fun followsTheFingerAndGoesBack() {
        drag(by = Offset(100f, 0f), letGo = false)
        // It only starts to follow after the touch slop.
        assertTrue(progress!! in 0.35f..0.5f, "progress: $progress")
        send(PointerEventType.Release, Offset(180f, 100f))
        assertEquals(1 to 0, completed to cancelled)
    }

    @Test
    fun aShortSwipeStaysUnlessItIsAFlick() {
        drag(by = Offset(45f, 0f))
        assertEquals(0 to 1, completed to cancelled)
        drag(by = Offset(45f, 0f), holds = false)
        assertEquals(1 to 1, completed to cancelled)
    }

    @Test
    fun otherDirectionsDoNothing() {
        drag(by = Offset(-70f, 0f))
        drag(by = Offset(0f, -90f))
        assertEquals(0 to 0, completed to cancelled)
    }
}
