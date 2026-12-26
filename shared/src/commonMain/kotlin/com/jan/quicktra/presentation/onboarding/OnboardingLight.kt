package com.jan.quicktra.presentation.onboarding

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.geometry.Offset
import com.jan.quicktra.presentation.main.LIGHT_IN_CENTER
import com.jan.quicktra.ui.glass.LightTargetEffect
import com.jan.quicktra.ui.glass.LocalGlassScene
import com.jan.quicktra.ui.glass.TiltingLightEffect
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first

/** Where the light is when the onboarding starts. */
internal val ONBOARDING_LIGHT_START = Offset(0.5f, 0f)

/** How long it stays there. */
internal const val ONBOARDING_LIGHT_START_MILLIS = 1_000L

// Of the scene. The last bit of the way to the top takes long and can't be seen.
private const val NEAR = 0.03f

/**
 * The light of the whole onboarding. It stays at the top for a second, and then goes to the center,
 * where it follows a tilt from then on.
 */
@Composable
internal fun OnboardingLightEffect() {
    val scene = LocalGlassScene.current
    var isInCenter by rememberSaveable { mutableStateOf(false) }

    LaunchedEffect(scene) {
        if (isInCenter) return@LaunchedEffect
        // The app starts in the dark. If the onboarding is shown again, the light first has to get there.
        snapshotFlow {
            scene.isVisible && (scene.light.position - ONBOARDING_LIGHT_START).getDistance() < NEAR
        }.first { it }
        delay(ONBOARDING_LIGHT_START_MILLIS)
        isInCenter = true
    }
    LightTargetEffect(if (isInCenter) LIGHT_IN_CENTER else ONBOARDING_LIGHT_START)
    if (isInCenter) TiltingLightEffect()
}
