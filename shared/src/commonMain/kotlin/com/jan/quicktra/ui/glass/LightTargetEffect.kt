package com.jan.quicktra.ui.glass

import androidx.compose.runtime.Composable
import androidx.compose.ui.geometry.Offset
import androidx.lifecycle.compose.LifecycleStartEffect

/**
 * Keeps the light of the [GlassScene] at [target], see [LightState.target], for as long as the screen
 * is on the back stack and visible. Null leaves the light alone.
 *
 * While one screen follows another, both are there for a moment. The newer one gets the light, and
 * the older one doesn't take it away again when it goes.
 */
@Composable
fun LightTargetEffect(target: Offset?) {
    val light = LocalGlassScene.current.light
    LifecycleStartEffect(target, light) {
        if (target != null) light.target = target
        onStopOrDispose { if (light.target == target) light.target = null }
    }
}
