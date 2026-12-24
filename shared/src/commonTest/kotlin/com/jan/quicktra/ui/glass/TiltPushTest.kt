package com.jan.quicktra.ui.glass

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.unit.Density
import kotlin.math.PI
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

private const val FRAME = 1f / 60f

class TiltPushTest {

    private val push = TiltPush(LightTilt(degreesToEdge = 25f, drift = 0.4f))

    /** Where the light should be after each frame of turning by [degrees] in total. */
    private fun turn(degrees: Offset, seconds: Float): List<Offset> {
        val speed = degrees * (PI.toFloat() / 180f / seconds)
        return List((seconds / FRAME).toInt()) { push.advance(FRAME, speed) }
    }

    private fun hold(seconds: Float) = turn(Offset.Zero, seconds)

    @Test
    fun aTiltPushesTowardsTheSideThatGoesDown() {
        val end = turn(Offset(10f, -5f), seconds = 0.3f).last()

        assertTrue(end.x > 0.3f && end.y < -0.15f, "$end")
    }

    @Test
    fun neverLeavesTheCircleButReachesItsEdge() {
        val points = turn(Offset(200f, 200f), seconds = 1f)

        assertTrue(points.all { it.getDistance() <= 1.0001f })
        assertTrue(points.last().getDistance() > 0.99f, "${points.last()}")
    }

    @Test
    fun driftsBackToTheCenterWhileThePhoneIsHeldTilted() {
        turn(Offset(25f, 0f), seconds = 0.3f)
        val back = hold(12f).map { it.x }

        assertTrue(back.zipWithNext().all { (before, now) -> now < before })
        assertTrue(back[60] > 0.7f, "too fast: ${back[60]}")
        assertTrue(back.last() < 0.02f, "still at ${back.last()}")
    }

    @Test
    fun driftsWhileTiltingToo() {
        val quick = turn(Offset(15f, 0f), seconds = 0.2f).last().x
        hold(60f)
        val slow = turn(Offset(15f, 0f), seconds = 4f).last().x

        assertTrue(slow < quick * 0.7f, "$slow after a slow tilt, $quick after a quick one")
    }

    @Test
    fun aTiltBackFromTheEdgeWorksAtOnce() {
        val edge = turn(Offset(300f, 0f), seconds = 1f).last().x
        val back = turn(Offset(-15f, 0f), seconds = 0.3f).last().x

        assertTrue(back < edge - 0.3f, "from $edge to $back")
    }

    @Test
    fun theLightFollowsSoftlyAndStaysInTheCircle() {
        val scene = Size(400f, 800f)
        val light = LightState(position = Offset(0.5f, 0.5f)).apply { target = Offset(0.5f, 0.5f) }
        val orbiter = LightOrbiter(light, LightOrbit())
        val away = (turn(Offset(40f, 0f), seconds = 0.2f) + hold(3f)).map {
            light.nudge = Offset(it.x * 200f / scene.width, it.y * 200f / scene.height)
            orbiter.advance(FRAME, scene, Density(1f))
            light.position.x * scene.width - 200f
        }

        // The tilt is over after 12 frames, but the light has only just started to move.
        assertTrue(away[11] < 60f, "${away[11]}")
        assertTrue(away.max() in 120f..200f, "${away.max()}")
        assertEquals(400f, light.position.y * scene.height, 0.01f)
        val steps = away.zipWithNext { a, b -> b - a }
        assertTrue(steps.zipWithNext { a, b -> b - a }.all { it in -1.5f..1.5f }, "jerky")
    }
}
