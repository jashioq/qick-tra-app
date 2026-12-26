package com.jan.quicktra.presentation.onboarding

import com.jan.quicktra.presentation.onboarding.onboarding1.EndlessRow
import com.jan.quicktra.presentation.onboarding.onboarding1.HEARD_PHRASES
import com.jan.quicktra.presentation.onboarding.onboarding1.turnedAt
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class EndlessRowTest {

    private val row = EndlessRow(widths = listOf(100f, 60f, 140f))

    private fun visible(scrolled: Float, width: Float): List<Pair<Int, Float>> = buildList {
        row.forEachVisible(scrolled, width) { index, left -> add(index to left) }
    }

    @Test
    fun itemsMoveToTheLeftAndStartOver() {
        assertEquals(listOf(0 to 0f, 1 to 100f, 2 to 160f), visible(scrolled = 0f, width = 200f))
        assertEquals(listOf(0 to -30f, 1 to 70f, 2 to 130f), visible(scrolled = 30f, width = 200f))
        assertEquals(listOf(2 to -40f, 0 to 100f), visible(scrolled = 200f, width = 200f))
        assertEquals(visible(scrolled = 30f, width = 200f), visible(scrolled = 330f, width = 200f))
    }

    @Test
    fun thereIsNeverAGapEvenIfTheScreenIsWiderThanTheRow() {
        for (scrolled in 0..700 step 7) {
            val items = visible(scrolled.toFloat(), width = 850f)
            assertTrue(items.first().second <= 0f)
            items.zipWithNext { (index, left), (_, next) -> assertEquals(left + row.widths[index], next) }
            assertTrue(items.last().let { (index, left) -> left + row.widths[index] } >= 850f)
        }
    }

    @Test
    fun phrasesTurnOnTheirWayAcrossTheScreen() {
        assertEquals(0f, turnedAt(center = 400f, width = 400f))
        assertEquals(0.5f, turnedAt(center = 200f, width = 400f), absoluteTolerance = 0.001f)
        assertEquals(1f, turnedAt(center = 0f, width = 400f))
    }

    @Test
    fun allPhrasesChange() {
        val phrases = HEARD_PHRASES.flatten()
        phrases.forEach { assertTrue(it.heard != it.written, "$it") }
        assertEquals(phrases.size, phrases.distinct().size)
    }
}
