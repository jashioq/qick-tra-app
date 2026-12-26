package com.jan.quicktra.presentation.onboarding

import androidx.compose.animation.core.EaseInCubic
import androidx.compose.animation.core.EaseOutCubic

// The new character comes in while the old one is still going.
private const val OUT_MILLIS = 240f
private const val IN_DELAY_MILLIS = 120f
private const val IN_MILLIS = 420f

/**
 * When the characters of a line are replaced by those of another one, from left to right. It depends on
 * where a character is and not on its number, because the characters of the two are not equally wide.
 *
 * @param startMillis when it gets to the left end.
 * @param pixelMillis how long it takes for a pixel.
 * @param width of the wider line.
 */
internal class LineReplacement(private val startMillis: Float, private val pixelMillis: Float, width: Float) {

    /** When it gets to the right end, and the next line can start. */
    val passedMillis = startMillis + width * pixelMillis

    /** When nothing changes anymore. */
    val endMillis = passedMillis + IN_DELAY_MILLIS + IN_MILLIS

    /** How much of an old character at [x] has gone, from 0 to 1. */
    fun gone(x: Float, millis: Float): Float =
        EaseInCubic.transform(((millis - startAt(x)) / OUT_MILLIS).coerceIn(0f, 1f))

    /** How much of a new character at [x] is there, from 0 to 1. */
    fun arrived(x: Float, millis: Float): Float =
        EaseOutCubic.transform(((millis - startAt(x) - IN_DELAY_MILLIS) / IN_MILLIS).coerceIn(0f, 1f))

    private fun startAt(x: Float) = startMillis + x * pixelMillis
}
