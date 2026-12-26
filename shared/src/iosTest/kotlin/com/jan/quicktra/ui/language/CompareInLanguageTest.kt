package com.jan.quicktra.ui.language

import kotlin.test.Test
import kotlin.test.assertEquals

class CompareInLanguageTest {

    @Test
    fun followsTheAlphabetOfTheLanguage() {
        val sorted = listOf("Angielski", "Litewski", "Łotewski", "Malajski", "Węgierski", "Wietnamski", "Włoski")
        assertEquals(sorted, sorted.reversed().sortedWith { a, b -> compareInLanguage(a, b, "pl") })
    }
}
