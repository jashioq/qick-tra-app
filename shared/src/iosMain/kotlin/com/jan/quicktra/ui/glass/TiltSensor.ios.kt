package com.jan.quicktra.ui.glass

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.geometry.Offset
import kotlin.math.hypot
import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.cinterop.useContents
import platform.CoreMotion.CMDeviceMotion
import platform.CoreMotion.CMMotionManager
import platform.Foundation.NSOperationQueue
import platform.UIKit.UIApplication
import platform.UIKit.UIInterfaceOrientationLandscapeLeft
import platform.UIKit.UIInterfaceOrientationLandscapeRight
import platform.UIKit.UIInterfaceOrientationPortraitUpsideDown
import platform.UIKit.UIWindowScene

private const val UPDATES_PER_SECOND = 60.0

// Slower than this, in radians per second, is only noise of the sensor. A phone on a table is still.
private const val NOISE = 0.015f

// Apple asks for no more than one per app.
private val motionManager by lazy { CMMotionManager() }

internal actual fun createTiltSensor(): TiltSensor = IosTiltSensor

/** Needs no permission. The simulator has no motion, so there the speed is always zero. */
private object IosTiltSensor : TiltSensor {

    override var speed by mutableStateOf(Offset.Zero)
        private set

    @OptIn(ExperimentalForeignApi::class)
    private fun speedOf(motion: CMDeviceMotion): Offset {
        // Around the axes of the device: x points to its right side and y to its top.
        val (x, y) = motion.rotationRate.useContents { x.toFloat() to y.toFloat() }
        if (hypot(x, y) < NOISE) return Offset.Zero
        return when (interfaceOrientation()) {
            UIInterfaceOrientationLandscapeRight -> Offset(x, -y)
            UIInterfaceOrientationLandscapeLeft -> Offset(-x, y)
            UIInterfaceOrientationPortraitUpsideDown -> Offset(-y, -x)
            else -> Offset(y, x)
        }
    }

    override fun start() {
        if (!motionManager.deviceMotionAvailable) return
        motionManager.deviceMotionUpdateInterval = 1 / UPDATES_PER_SECOND
        motionManager.startDeviceMotionUpdatesToQueue(NSOperationQueue.mainQueue) { motion, _ ->
            // One can still be on its way after the stop.
            if (motion != null && motionManager.deviceMotionActive) speed = speedOf(motion)
        }
    }

    override fun stop() {
        motionManager.stopDeviceMotionUpdates()
        speed = Offset.Zero
    }

    private fun interfaceOrientation() = UIApplication.sharedApplication.connectedScenes
        .firstNotNullOfOrNull { it as? UIWindowScene }
        ?.interfaceOrientation
}
