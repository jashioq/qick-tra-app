package com.jan.quicktra.presentation.onboarding.onboarding1

// Where the center of a phrase is, as a fraction of the width, when it starts to turn into how it is
// written, and when it is done. Before and after, a phrase that fits on the screen can be read in full.
private const val TURN_START = 0.64f
private const val TURN_END = 0.36f

/** How much of a phrase with its center at [center] has turned, from 0 to 1, in a row this [wide][width]. */
internal fun turnedAt(center: Float, width: Float): Float =
    ((TURN_START - center / width) / (TURN_START - TURN_END)).coerceIn(0f, 1f)

/**
 * Items that move to the left one after the other, and start over from the right without an end.
 *
 * @param widths of the items, including the gap between them.
 */
internal class EndlessRow(val widths: List<Float>) {

    val length = widths.sum()

    /** Calls [onItem] with the index and the left edge of all that can be seen in a row this [wide][width]. */
    inline fun forEachVisible(scrolled: Float, width: Float, onItem: (index: Int, left: Float) -> Unit) {
        var left = 0f - scrolled.mod(length)
        var index = 0
        while (left < width) {
            if (left + widths[index] > 0f) onItem(index, left)
            left += widths[index]
            index = (index + 1) % widths.size
        }
    }
}
