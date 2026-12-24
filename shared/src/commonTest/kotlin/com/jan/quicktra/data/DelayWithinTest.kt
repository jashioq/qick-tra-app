package com.jan.quicktra.data

import com.jan.quicktra.data.repository.delayWithin
import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertTrue
import kotlin.time.Duration
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.seconds
import kotlin.time.measureTime
import kotlinx.coroutines.delay
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.currentTime
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.testTimeSource

/** Runs in virtual time. */
class DelayWithinTest {

    private val range = 2.seconds..5.seconds

    private suspend fun TestScope.timeFor(response: Duration, random: Random = Random(1)): Duration =
        testTimeSource.measureTime {
            delayWithin(range, testTimeSource, random) { delay(response) }
        }

    @Test
    fun aFastResponseWaitsForARandomPointInTheRange() = runTest {
        val random = Random(1)
        val times = List(200) { timeFor(response = 500.milliseconds, random) }

        assertTrue(times.all { it in range }, "from ${times.min()} to ${times.max()}")
        // Spread over the range and counted from the call, not from the response.
        assertTrue(times.min() < 2.2.seconds, "${times.min()}")
        assertTrue(times.max() > 4.8.seconds, "${times.max()}")
    }

    @Test
    fun aResponseAfterTheLowerBoundIsNotHeldBack() = runTest {
        listOf(2.seconds, 3.seconds, 7.seconds).forEach {
            assertEquals(it, timeFor(response = it))
        }
    }

    @Test
    fun aFailureIsNotHeldBack() = runTest {
        assertFailsWith<IllegalStateException> {
            delayWithin(range, testTimeSource) {
                delay(500)
                error("offline")
            }
        }

        assertEquals(500, currentTime)
    }
}
