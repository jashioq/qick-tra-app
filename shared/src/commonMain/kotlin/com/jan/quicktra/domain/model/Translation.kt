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
