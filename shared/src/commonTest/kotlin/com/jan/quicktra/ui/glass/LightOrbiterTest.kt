package com.jan.quicktra.ui.glass

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import kotlin.math.PI
import kotlin.math.abs
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

private const val FRAME = 1f / 60f

class LightOrbiterTest {

    private val scene = Size(400f, 800f)
    private val orbit = LightOrbit(inset = 0.05f, cornerRadius = 40.dp, secondsPerRound = 20f)
    private val path = Rect(20f, 20f, 380f, 780f)

    private val light = LightState(position = Offset(0.5f, 0.5f))
    private val orbiter = LightOrbiter(light, orbit)

    /** Where the light is after each frame, in pixels. */
    private fun run(seconds: Float): List<Offset> = List((seconds / FRAME).toInt()) {
        orbiter.advance(FRAME, scene, Density(1f))
        pixels()
    }

    private fun pixels() = Offset(light.position.x * scene.width, light.position.y * scene.height)

    /** How far a point is from the outline of the path. */
    private fun offPath(point: Offset): Float {
        val x = abs(point.x - path.center.x) - (path.width / 2 - 40f)
        val y = abs(point.y - path.center.y) - (path.height / 2 - 40f)
        val beyond = Offset(maxOf(x, 0f), maxOf(y, 0f)).getDistance()
        return abs(beyond + minOf(maxOf(x, y), 0f) - 40f)
    }

    @Test
    fun goesAllTheWayAroundAtAnEvenSpeed() {
        val points = List(1_001) { pointOnRoundedRect(path, 40f, it / 1_000f) }

        assertTrue(points.all { offPath(it) < 0.01f })
        assertTrue((points.first() - points.last()).getDistance() < 0.01f)
        val steps = points.zipWithNext { a, b -> (b - a).getDistance() }
        assertTrue(steps.max() - steps.min() < 0.01f, "from ${steps.min()} to ${steps.max()}")
        assertEquals(20f, points.minOf { it.y }, 0.01f)
        assertEquals(780f, points.maxOf { it.y }, 0.01f)
    }

    @Test
    fun staysOnThePathThroughTheCorners() {
        run(4f)

        assertTrue(run(20f).all { offPath(it) < 0.1f })
    }

    @Test
    fun visitsTheTargetAndComesBackToThePath() {
        run(5f)
        light.target = Offset(0.5f, 0.4f)
        run(5f)
        assertTrue((pixels() - Offset(200f, 320f)).getDistance() < 0.1f)

        light.target = null
        run(4f)
        assertTrue(offPath(pixels()) < 0.1f)
    }

    @Test
    fun startsAtTheTopCenterAfterATarget() {
        run(7f)
        light.target = Offset(0.5f, 0f)
        run(5f)
        assertTrue((pixels() - Offset(200f, 0f)).getDistance() < 0.1f)

        light.target = null
        run(3f)
        val top = path.width / 2 - 40f
        val round = 2 * (path.width + path.height - 4 * 40f) + 2 * PI.toFloat() * 40f
        val gone = round / orbit.secondsPerRound * 3f - top
        val expected = path.topRight + Offset(0f, gone - PI.toFloat() * 20f + 40f)
        // Give or take a frame.
        assertTrue((pixels() - expected).getDistance() < 2f, "${pixels()}, not $expected")
    }

    @Test
    fun loadingLeavesThePathWhereItWas() {
        light.target = Offset(0.5f, 0f)
        run(5f)
        light.target = null
        light.isLoading = true
        run(4f)
        light.isLoading = false
        val back = run(2f)

        // On its way back it can only be above the center if the path waited at the top.
        assertTrue(back.last().y < 100f, "${back.last()}")
    }

    @Test
    fun neverSnapsNotEvenWhenTheTargetChangesOnTheWay() {
        val points = run(3f).toMutableList()
        listOf(Offset(0.5f, 0.9f), Offset(0.2f, 0.1f), null, Offset(0.9f, 0.5f), null).forEach {
            light.target = it
            // Shorter than a glide takes.
            points += run(0.4f)
        }

        val steps = points.zipWithNext { a, b -> b - a }
        val turns = steps.zipWithNext { a, b -> (b - a).getDistance() }
        // Pixels per frame. At most the pull of the spring over the longest way across the scene.
        assertTrue(steps.maxOf { it.getDistance() } < 30f, "${steps.maxOf { it.getDistance() }}")
        assertTrue(turns.max() < 900f * 16f * FRAME * FRAME * 1.5f, "${turns.max()}")
    }

    @Test
    fun staysInTheCenterWhileLoading() {
        run(5f)
        // Goes before a target.
        light.target = Offset(0.5f, 0f)
        light.isLoading = true
        run(4f)
        assertTrue(run(2f).all { (it - Offset(200f, 400f)).getDistance() < 0.1f })

        light.target = null
        light.isLoading = false
        run(4f)
        assertTrue(offPath(pixels()) < 0.1f)
    }

    @Test
    fun loadingNeverSnaps() {
        val points = run(3f).toMutableList()
        listOf(true, false, true, false).forEach {
            light.isLoading = it
            points += run(0.7f)
        }

        val steps = points.zipWithNext { a, b -> b - a }
        val turns = steps.zipWithNext { a, b -> (b - a).getDistance() }
        assertTrue(steps.maxOf { it.getDistance() } < 30f, "${steps.maxOf { it.getDistance() }}")
        assertTrue(turns.max() < 900f * 16f * FRAME * FRAME * 1.5f, "${turns.max()}")
    }

    @Test
    fun movesFasterTheFurtherItHasToGo() {
        fun fastest(target: Offset): Float {
            val light = LightState(position = Offset(0.5f, 0.1f))
            light.target = target
            val orbiter = LightOrbiter(light, orbit)
            var last = light.position
            return (1..120).maxOf {
                orbiter.advance(FRAME, scene, Density(1f))
                (light.position - last).getDistance().also { last = light.position }
            }
        }

        assertEquals(4f, fastest(Offset(0.5f, 0.9f)) / fastest(Offset(0.5f, 0.3f)), 0.05f)
    }
}
