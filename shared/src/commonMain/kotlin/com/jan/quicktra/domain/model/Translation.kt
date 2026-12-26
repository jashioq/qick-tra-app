package com.jan.quicktra.domain.model

import kotlin.time.Instant

/** A saved translation. */
data class Translation(
    val id: Long,
    /** What the user typed. */
    val sourceText: String,
    val targetLanguage: String,
    /** [sourceText] as the service understood it, in its original script. */
    val phrase: String,
    val translation: String,
    val words: List<TranslatedWord>,
    val explanation: String,
    val createdAt: Instant,
)

data class TranslatedWord(
    val word: String,
    val reading: String,
    val meaning: String,
    val explanation: String,
)

/**
 * Every word in these translations once, in the order they come in. Of the same word in several of
 * them, that is the first one, so the newest if the newest translation comes first.
 */
fun List<Translation>.uniqueWords(): List<TranslatedWord> =
    flatMap { it.words }.filter { it.word.isNotBlank() }.distinctBy { it.word.asKey() }

/** The translation that this [word] of [uniqueWords] is from, or null if there is none. */
fun List<Translation>.sourceOf(word: String): Translation? =
    find { translation -> translation.words.any { it.isSameWordAs(word) } }

/** Whether both are the same word, whatever their case. */
fun TranslatedWord.isSameWordAs(other: String): Boolean = word.asKey() == other.asKey()

private fun String.asKey() = trim().lowercase()
