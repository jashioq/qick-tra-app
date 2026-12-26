package com.jan.quicktra.ui.glass

import androidx.compose.animation.core.EaseInOut
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind

private const val LIGHT_UP_SECONDS = 0.8f

// The app is ready once this many frames in a row took no longer than this and got to the screen. After an
// install that can take a second or two, because the shaders are compiled then.
private const val STEADY_FRAMES = 10
private const val STEADY_SECONDS = 0.05f

// Then it goes ahead anyway, however slow the frames are.
private const val MOST_SECONDS_IN_THE_DARK = 3f

// All but invisible. If the dark covered everything, nothing under it would be drawn, and the shaders would
// only be compiled once it fades.
private const val DARKEST = 254f / 255f

/**
 * Gets something that is another one for each frame that is shown. Null if that isn't known, and then
 * only the time between frames counts.
 */
internal val LocalFrameOnScreen = staticCompositionLocalOf<() -> Any?> { { null } }

/**
 * Lets the [scene] come up out of the dark once. It starts out as the bare sheet, which is also what the
 * launch screen looks like. All that is slow at the start happens before, where it can't be seen, and
 * can't make an animation skip. Goes over everything else.
 */
@Composable
internal fun LightingUp(scene: GlassSceneState) {
    if (scene.isLit) return
    val frameOnScreen = LocalFrameOnScreen.current
    var lit by remember { mutableFloatStateOf(0f) }

    LaunchedEffect(scene, frameOnScreen) {
        var steady = 0
        var shown: Any? = null
        var waited = 0f
        forEachFrame { seconds ->
            // A long frame counts as no more than a tenth of a second here.
            waited += seconds
            val last = shown
            shown = frameOnScreen()
            val isShown = shown == null || shown != last
            steady = if (seconds < STEADY_SECONDS && isShown) steady + 1 else 0
            steady < STEADY_FRAMES && waited < MOST_SECONDS_IN_THE_DARK
        }
        scene.isVisible = true
        forEachFrame { seconds ->
            lit += seconds / LIGHT_UP_SECONDS
            lit < 1f
        }
        scene.isLit = true
    }
    LivelyEffect(true)
    Spacer(
        Modifier.fillMaxSize().drawBehind {
            drawRect(scene.frost.color, alpha = DARKEST * (1f - EaseInOut.transform(lit.coerceAtMost(1f))))
        },
    )
}
