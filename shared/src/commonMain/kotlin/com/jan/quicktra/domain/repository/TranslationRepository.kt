package com.jan.quicktra.domain.repository

import com.jan.quicktra.domain.model.Translation
import kotlinx.coroutines.flow.Flow

interface TranslationRepository {
    /** All saved translations, newest first. */
    val translations: Flow<List<Translation>>

    /** Translates [text] and saves the outcome. [targetLanguage] is a language code, such as "en". */
    suspend fun translate(text: String, targetLanguage: String): Result<Translation>
}
