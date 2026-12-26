package com.jan.quicktra.fake

import com.jan.quicktra.domain.model.Language
import com.jan.quicktra.domain.repository.SettingsRepository
import kotlinx.coroutines.flow.MutableStateFlow

class FakeSettingsRepository(override val phoneLanguage: Language = Language.English) : SettingsRepository {

    override val appLanguage = MutableStateFlow(Language.English)
    override val translationLanguage = MutableStateFlow(Language.English)

    /** Set to make writes fail. */
    var failure: Throwable? = null

    override suspend fun setAppLanguage(language: Language) = set(appLanguage, language)

    override suspend fun setTranslationLanguage(language: Language) = set(translationLanguage, language)

    private fun set(setting: MutableStateFlow<Language>, language: Language): Result<Unit> {
        failure?.let { return Result.failure(it) }
        setting.value = language
        return Result.success(Unit)
    }
}
