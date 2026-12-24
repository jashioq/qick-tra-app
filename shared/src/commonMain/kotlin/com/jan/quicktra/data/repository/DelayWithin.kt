package com.jan.quicktra.data.repository

import kotlin.random.Random
import kotlin.time.Duration
import kotlin.time.TimeSource
import kotlinx.coroutines.delay

/**
 * Runs [block] and returns its result. If that took less than the start of [range], it first waits
 * until a random point in the range, counted from the call. A failure is thrown without waiting.
 */
internal suspend fun <T> delayWithin(
    range: ClosedRange<Duration>,
    timeSource: TimeSource = TimeSource.Monotonic,
    random: Random = Random,
    block: suspend () -> T,
): T {
    val start = timeSource.markNow()
    val result = block()
    if (start.elapsedNow() < range.start) {
        val end = range.start + (range.endInclusive - range.start) * random.nextDouble()
        delay(end - start.elapsedNow())
    }
    return result
}
