package com.jan.quicktra.ui.glass

import androidx.compose.animation.core.EaseInOut
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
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

// The same for the frames with the [ShaderWarmUp], which come first.
private const val WARM_FRAMES = 3

// Then it goes ahead anyway, however slow the frames are.
private const val MOST_SECONDS_IN_THE_DARK = 5f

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
    var isWarm by remember { mutableStateOf(false) }

    LaunchedEffect(scene, frameOnScreen) {
        var shown: Any? = null
        var waited = 0f
        suspend fun waitForSteady(frames: Int) {
            var steady = 0
            forEachFrame { seconds ->
                // A long frame counts as no more than a tenth of a second here.
                waited += seconds
                val last = shown
                shown = frameOnScreen()
                val isShown = shown == null || shown != last
                steady = if (seconds < STEADY_SECONDS && isShown) steady + 1 else 0
                steady < frames && waited < MOST_SECONDS_IN_THE_DARK
            }
        }
        waitForSteady(WARM_FRAMES)
        isWarm = true
        // Then the scene as it will be seen. With the sheet of the warm-up, it is drawn in another way.
        waitForSteady(STEADY_FRAMES)
        scene.isVisible = true
        forEachFrame { seconds ->
            lit += seconds / LIGHT_UP_SECONDS
            lit < 1f
        }
        scene.isLit = true
    }
    LivelyEffect(true)
    if (!isWarm) ShaderWarmUp(scene)
    Spacer(
        Modifier.fillMaxSize().drawBehind {
            drawRect(scene.frost.color, alpha = DARKEST * (1f - EaseInOut.transform(lit.coerceAtMost(1f))))
        },
    )
}
