package com.jan.quicktra.domain.repository

import com.jan.quicktra.domain.model.Language
import kotlinx.coroutines.flow.Flow

interface SettingsRepository {
    /** What the phone is set to, or English if the app can't translate into that. */
    val phoneLanguage: Language

    /** Of everything the app itself says. That of the phone, if the app has it, until one is chosen. */
    val appLanguage: Flow<Language>

    /** What [TranslationRepository.translate] translates into. English until one is chosen. */
    val translationLanguage: Flow<Language>

    suspend fun setAppLanguage(language: Language): Result<Unit>

    suspend fun setTranslationLanguage(language: Language): Result<Unit>
}
