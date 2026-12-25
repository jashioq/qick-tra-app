package com.jan.quicktra.ui.glass

import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.ui.FrameRateCategory
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.preferredFrameRate
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

// While only the light goes around. It is so soft and slow that more can't be told apart, but every
// frame runs the shaders for the whole screen, which is what makes a phone warm.
private const val CALM_FRAMES_PER_SECOND = 30f

// While something happens by itself. Whatever moves a component gets the full rate of the screen
// anyway, and so does everything that follows a touch.
private const val LIVELY_FRAMES_PER_SECOND = 60f

// Long enough for what a touch sets off, such as the glow of a button.
private const val RESPONDING_MILLIS = 1_000L

/** Draws the [scene] less often while nothing but its light moves, see [GlassSceneState.isLively]. */
internal fun Modifier.sceneFrameRate(scene: GlassSceneState): Modifier =
    this
        .then(
            when {
                // From the moment the finger is down. Asking for more only when something starts to
                // move is too late: its first frames would still come at the calm rate.
                scene.isResponding -> Modifier.preferredFrameRate(FrameRateCategory.High)
                scene.isLively -> Modifier.preferredFrameRate(LIVELY_FRAMES_PER_SECOND)
                else -> Modifier.preferredFrameRate(CALM_FRAMES_PER_SECOND)
            },
        )
        .pointerInput(scene) {
            coroutineScope {
                awaitPointerEventScope {
                    while (true) {
                        // Only watches, before anyone else gets it.
                        val event = awaitPointerEvent(PointerEventPass.Initial)
                        val isTouched = event.changes.any { it.pressed }
                        if (isTouched == scene.isTouched) continue
                        scene.isTouched = isTouched
                        if (!isTouched) {
                            // Undispatched, so that it can't be canceled between the two counts.
                            launch(start = CoroutineStart.UNDISPATCHED) { scene.respond() }
                        }
                    }
                }
            }
        }

/**
 * Draws as many frames as the screen can show for a moment. A touch does it by itself, but the keys
 * of the keyboard are not in the scene, so typing has to call this.
 */
internal suspend fun GlassSceneState.respond() {
    recentTouches++
    try {
        delay(RESPONDING_MILLIS)
    } finally {
        recentTouches--
    }
}

/**
 * Keeps the [GlassScene] at a high frame rate while [isAnimating]. Only needed for animations that
 * neither move a component nor follow a touch, such as a change of shape or color.
 */
@Composable
fun LivelyEffect(isAnimating: Boolean) {
    val scene = LocalGlassScene.current
    DisposableEffect(scene, isAnimating) {
        if (isAnimating) scene.liveliness++
        onDispose { if (isAnimating) scene.liveliness-- }
    }
}
