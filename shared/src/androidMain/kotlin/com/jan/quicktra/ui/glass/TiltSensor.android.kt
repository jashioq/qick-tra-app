package com.jan.quicktra.ui.glass

import androidx.compose.ui.geometry.Offset

/** Not implemented: the light stays at its target. */
internal actual fun createTiltSensor(): TiltSensor = object : TiltSensor {
    override val speed = Offset.Zero
    override fun start() = Unit
    override fun stop() = Unit
}
