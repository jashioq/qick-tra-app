package com.jan.quicktra.data.network

import kotlinx.serialization.Serializable

@Serializable
data class TranslationRequest(
    val text: String,
    val targetLanguage: String,
)

@Serializable
data class TranslationResponse(
    val phrase: String,
    val translation: String,
    val words: List<Word>,
    val explanation: String,
) {
    @Serializable
    data class Word(
        val word: String,
        val reading: String,
        val meaning: String,
        val explanation: String,
    )
}
