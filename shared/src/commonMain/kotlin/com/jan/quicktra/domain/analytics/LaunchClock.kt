package com.jan.quicktra.domain.analytics

import kotlin.time.Duration
import kotlin.time.TimeSource

/** Starts when it is made, which `initKoin` does right at the start of the app. */
class LaunchClock(timeSource: TimeSource = TimeSource.Monotonic) {
    private val launch = timeSource.markNow()

    /** Also counts the time in the background. */
    val sinceLaunch: Duration get() = launch.elapsedNow()
}
