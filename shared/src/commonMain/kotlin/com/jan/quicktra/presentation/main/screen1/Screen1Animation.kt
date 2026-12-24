package com.jan.quicktra.presentation.main.screen1

import androidx.compose.animation.core.EaseInOut
import androidx.compose.animation.core.animate
import androidx.compose.animation.core.tween
import androidx.compose.runtime.Stable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameMillis

private const val MELT_MILLIS = 700
private const val GROW_MILLIS = 600
private const val TYPE_MILLIS = 1_000
private const val SLIDE_MILLIS = 700

/**
 * How a translation is made and revealed, one step after the other:
 *
 * 1. The input and the button melt into one plate.
 * 2. The first item of the list takes the place of that plate, looking just the same, and grows to
 *    the height of its text.
 * 3. The text appears in it, character by character.
 * 4. The bar slides back in from the top and pushes the list down.
 */
@Stable
internal class Screen1Animation {
    /** 0: the input and the button are two plates. 1: they are one. */
    var melt by mutableFloatStateOf(0f)
        private set

    val isMelting by derivedStateOf { melt > 0f }

    /** True once the new translation has taken the place of the bar. */
    var showsNewTranslation by mutableStateOf(false)
        private set

    /** Height of the new translation, from 0, as high as the bar, to 1, as high as its text needs. */
    var growth by mutableFloatStateOf(1f)
        private set

    /** How much of its text is there. */
    var typed by mutableFloatStateOf(1f)
        private set

    /** 0: the bar is above the screen, with the list in its place. 1: it is above the list. */
    var barPosition by mutableFloatStateOf(1f)
        private set

    /** Runs all of it. [awaitTranslation] returns when there is a new translation to reveal. */
    suspend fun run(awaitTranslation: suspend () -> Unit) {
        showsNewTranslation = false
        ease(from = melt, to = 1f, MELT_MILLIS) { melt = it }
        awaitTranslation()

        // All at once, so that nothing can be seen of the change. At the start of a frame, because
        // the first is read by composition and the others only later, by layout.
        withFrameMillis {
            showsNewTranslation = true
            growth = 0f
            typed = 0f
            barPosition = 0f
            melt = 0f
        }
        ease(from = 0f, to = 1f, GROW_MILLIS) { growth = it }
        ease(from = 0f, to = 1f, TYPE_MILLIS) { typed = it }
        ease(from = 0f, to = 1f, SLIDE_MILLIS) { barPosition = it }
    }

    /** Lets the bar become two plates again, after a translation has failed. */
    suspend fun separate() {
        if (melt > 0f) ease(from = melt, to = 0f, MELT_MILLIS) { melt = it }
    }

    private suspend fun ease(from: Float, to: Float, millis: Int, onValue: (Float) -> Unit) =
        animate(from, to, animationSpec = tween(millis, easing = EaseInOut)) { value, _ ->
            onValue(value)
        }
}
