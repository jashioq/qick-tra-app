package com.jan.quicktra.ui.glass

import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.geometry.Offset

/** Tells how the device is being tilted right now. */
internal interface TiltSensor {
    /**
     * How fast it turns, in radians per second. Positive x while its right side goes down, positive y
     * while its lower side does, as the screen is currently held. Zero while it is still, at any angle.
     * Snapshot state, so a change can be waited for.
     */
    val speed: Offset

    fun start()

    fun stop()
}

internal expect fun createTiltSensor(): TiltSensor

/** The one of the device, except in tests. */
internal val LocalTiltSensor = staticCompositionLocalOf { createTiltSensor() }
