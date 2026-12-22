package com.jan.quicktra.ui.glass

import androidx.compose.animation.core.Spring
import androidx.compose.runtime.MonotonicFrameClock
import androidx.compose.ui.geometry.Offset
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestCoroutineScheduler
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest

/** A display frame every 16 ms of the test's virtual time, which also gives the frame times. */
@OptIn(ExperimentalCoroutinesApi::class)
private class TestFrameClock(private val scheduler: TestCoroutineScheduler) : MonotonicFrameClock {
    override suspend fun <R> withFrameNanos(onFrame: (Long) -> R): R {
        delay(16)
        return onFrame(scheduler.currentTime * 1_000_000L)
    }
}

@OptIn(ExperimentalCoroutinesApi::class)
class LightControllerTest {

    private fun TestScope.move(
        controller: LightController,
        target: Offset,
        stiffness: Float = Spring.StiffnessVeryLow,
    ) = launch(TestFrameClock(testScheduler)) { controller.moveTo(target, stiffness) }

    private fun TestScope.advance(millis: Long) {
        advanceTimeBy(millis)
        runCurrent()
    }

    @Test
    fun arrivesExactlyAtTheTarget() = runTest {
        val light = LightState(position = Offset(0.1f, 0.1f))

        move(LightController(light), Offset(0.9f, 0.7f))
        advanceUntilIdle()

        assertEquals(Offset(0.9f, 0.7f), light.position)
    }

    @Test
    fun startsGentlyAndMovesFasterTheFurtherItHasToGo() = runTest {
        val near = LightState(position = Offset(0f, 0f))
        val far = LightState(position = Offset(0f, 0f))
        move(LightController(near), Offset(0.2f, 0f))
        move(LightController(far), Offset(0.8f, 0f))

        advance(64)
        val early = far.position.x
        advance(64)

        assertTrue(far.position.x - early > early, "no ease in")
        assertEquals(4f, far.position.x / near.position.x, absoluteTolerance = 0.05f)
    }

    @Test
    fun aNewTargetTakesOverWithoutAJump() = runTest {
        val light = LightState(position = Offset(0f, 0f))
        val controller = LightController(light)
        move(controller, Offset(1f, 0f))
        advance(160)
        val turned = light.position

        move(controller, Offset(0f, 1f))
        advance(32)
        assertTrue((light.position - turned).getDistance() < 0.2f)
        advanceUntilIdle()

        assertEquals(Offset(0f, 1f), light.position)
    }

    @Test
    fun keepsUpWithATargetThatMovesEveryFrame() = runTest {
        val light = LightState(position = Offset(0f, 0f))
        val controller = LightController(light)

        // Like a finger dragging for half a second.
        for (frame in 1..30) {
            move(controller, Offset(frame * 0.02f, 0f), Spring.StiffnessLow)
            advance(16)
        }
        assertTrue(light.position.x in 0.35f..0.6f, "at ${light.position.x}")
        advanceUntilIdle()

        assertEquals(Offset(30 * 0.02f, 0f), light.position)
    }

    @Test
    fun aJumpStopsTheGlideAndTheNextOneStartsThere() = runTest {
        val light = LightState(position = Offset(0f, 0f))
        val controller = LightController(light)
        move(controller, Offset(1f, 1f))
        advance(160)

        controller.jumpTo(Offset(0.3f, 0.4f))
        advanceUntilIdle()
        assertEquals(Offset(0.3f, 0.4f), light.position)

        move(controller, Offset(0.5f, 0.4f))
        advance(64)
        assertTrue(light.position.x in 0.3f..0.5f)
        assertEquals(0.4f, light.position.y)
    }
}
