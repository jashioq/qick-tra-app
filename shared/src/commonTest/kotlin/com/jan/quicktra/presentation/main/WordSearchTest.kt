package com.jan.quicktra.presentation.main

import com.jan.quicktra.domain.model.TranslatedWord
import com.jan.quicktra.presentation.main.words.WordSearch
import com.jan.quicktra.presentation.main.words.simplified
import com.jan.quicktra.presentation.main.words.typos
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class WordSearchTest {

    private fun word(word: String, reading: String, meaning: String) =
        TranslatedWord(word, reading, meaning, explanation = "")

    private val search = WordSearch(
        listOf(
            word("ありがとう", "arigatou", "Thank you"),
            word("水", "mizu", "water"),
            word("何", "nan", "what"),
            word("トイレ", "toire", "toilet"),
            word("駅長", "ekichou", "station master"),
            word("駅", "eki", "station"),
            word("いくら", "ikura", "how much"),
            word("żółć", "żółć", "bile"),
            word("restauracja", "restauracja", "restaurant"),
        ),
    )

    private fun find(query: String) = search.find(query).map { it.word }

    @Test
    fun aBlankQueryFindsEverythingInOrder() {
        assertEquals(9, find("").size)
        assertEquals(find(""), find("  "))
        assertEquals("ありがとう", find("").first())
    }

    @Test
    fun findsByWordReadingAndTranslation() {
        assertEquals(listOf("水"), find("水"))
        assertEquals(listOf("水"), find("mizu"))
        assertEquals(listOf("水"), find("Water"))
    }

    @Test
    fun forgivesTypos() {
        assertEquals("ありがとう", find("arigatuo").first())
        assertEquals("ありがとう", find("thnak you").first())
        assertEquals("水", find("watre").first())
        assertEquals("restauracja", find("restarant").first())
        // While it is still being typed.
        assertEquals("restauracja", find("resturau").first())
    }

    @Test
    fun bestMatchesComeFirst() {
        assertEquals(listOf("駅", "駅長"), find("station"))
        assertEquals(listOf("駅", "駅長"), find("eki"))
        assertEquals(listOf("駅", "駅長"), find("駅"))
        assertEquals(listOf("駅長"), find("master station"))
    }

    @Test
    fun aRealWordIsNotTakenForAMisspelledOne() {
        // One letter away from the start of "water".
        assertEquals(listOf("何"), find("what"))
    }

    @Test
    fun ignoresAccentsSpacesAndTheKindOfKana() {
        assertEquals(listOf("żółć"), find("zolc"))
        assertEquals(listOf("トイレ"), find("といれ"))
        assertEquals(listOf("いくら"), find("howmuch"))
        assertEquals("ad 12 its", "  Ａｄ  １２, it’s! ".simplified())
    }

    @Test
    fun aPhraseFindsItsWordsIfNothingIsAllOfIt() {
        assertEquals(setOf("水", "駅"), find("mizu eki").take(2).toSet())
    }

    @Test
    fun findsNothingForSomethingElse() {
        assertEquals(emptyList(), find("xylophone"))
        assertEquals(emptyList(), WordSearch(emptyList()).find("a"))
    }

    @Test
    fun countsTypos() {
        assertEquals(0, typos("eki", "eki", limit = 1))
        assertEquals(1, typos("eik", "eki", limit = 1))
        assertEquals(1, typos("ekki", "eki", limit = 1))
        assertNull(typos("eki", "mizu", limit = 1))
        assertEquals(1, typos("statoi", "station", limit = 1, onlyStart = true))
        assertNull(typos("statoi", "stationary", limit = 1))
    }
}
