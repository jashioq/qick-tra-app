package com.jan.quicktra.ui.glass

import androidx.compose.animation.core.Spring
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.positionChangedIgnoreConsumed
import androidx.compose.ui.input.pointer.pointerInput
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.launch

// Stiffer than a tap's glide, so that the light stays close behind a moving finger.
private const val DRAG_STIFFNESS = Spring.StiffnessLow

/**
 * Glides the light to where this is touched, and has it follow the finger from there. It only
 * watches, so whatever is under the finger still gets its taps and scrolls.
 *
 * Put it on the [GlassScene]: the light's position is a fraction of the scene.
 */
fun Modifier.moveLightWithFinger(controller: LightController): Modifier =
    pointerInput(controller) {
        coroutineScope {
            awaitEachGesture {
                fun fraction(point: Offset) = Offset(point.x / size.width, point.y / size.height)

                // The initial pass comes first, before a button or a scroll can take the gesture.
                val down = awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
                val start = fraction(down.position)
                launch { controller.moveTo(start) }

                var dragging = false
                while (true) {
                    val change = awaitPointerEvent(PointerEventPass.Initial)
                        .changes.firstOrNull { it.id == down.id }
                    if (change == null || !change.pressed) break
                    // A finger that only wobbles is still a tap.
                    if ((change.position - down.position).getDistance() > viewConfiguration.touchSlop) {
                        dragging = true
                    }
                    if (dragging && change.positionChangedIgnoreConsumed()) {
                        val target = fraction(change.position)
                        launch { controller.moveTo(target, DRAG_STIFFNESS) }
                    }
                }
            }
        }
    }
