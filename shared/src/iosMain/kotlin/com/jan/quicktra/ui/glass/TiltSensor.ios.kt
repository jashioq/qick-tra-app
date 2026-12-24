package com.jan.quicktra.ui.glass

import androidx.compose.ui.geometry.Offset
import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.cinterop.useContents
import platform.CoreMotion.CMMotionManager
import platform.UIKit.UIApplication
import platform.UIKit.UIInterfaceOrientationLandscapeLeft
import platform.UIKit.UIInterfaceOrientationLandscapeRight
import platform.UIKit.UIInterfaceOrientationPortraitUpsideDown
import platform.UIKit.UIWindowScene

private const val UPDATES_PER_SECOND = 60.0

// Apple asks for no more than one per app.
private val motionManager by lazy { CMMotionManager() }

internal actual fun createTiltSensor(): TiltSensor = IosTiltSensor

/** Needs no permission. The simulator has no motion, so there the speed is always zero. */
private object IosTiltSensor : TiltSensor {

    @OptIn(ExperimentalForeignApi::class)
    override val speed: Offset
        get() {
            // Around the axes of the device: x points to its right side and y to its top.
            val (x, y) = motionManager.deviceMotion?.rotationRate
                ?.useContents { x.toFloat() to y.toFloat() }
                ?: return Offset.Zero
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
        motionManager.startDeviceMotionUpdates()
    }

    override fun stop() = motionManager.stopDeviceMotionUpdates()

    private fun interfaceOrientation() = UIApplication.sharedApplication.connectedScenes
        .firstNotNullOfOrNull { it as? UIWindowScene }
        ?.interfaceOrientation
}
