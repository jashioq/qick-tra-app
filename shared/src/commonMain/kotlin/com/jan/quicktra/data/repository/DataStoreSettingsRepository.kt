package com.jan.quicktra.data.repository

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.stringPreferencesKey
import com.jan.quicktra.data.datastore.observe
import com.jan.quicktra.data.datastore.write
import com.jan.quicktra.domain.model.Language
import com.jan.quicktra.domain.repository.SettingsRepository
import kotlinx.coroutines.flow.Flow

/** @param phoneLanguageCode the app is in that language until one is chosen, if it can be. */
class DataStoreSettingsRepository(
    private val dataStore: DataStore<Preferences>,
    phoneLanguageCode: String,
) : SettingsRepository {

    override val phoneLanguage: Language = Language.ofCode(phoneLanguageCode) ?: Language.English

    override val appLanguage: Flow<Language> =
        dataStore.observe { Language.ofCode(it[APP_LANGUAGE]) ?: Language.forPhone(phoneLanguageCode) }

    override val translationLanguage: Flow<Language> =
        dataStore.observe { Language.ofCode(it[TRANSLATION_LANGUAGE]) ?: Language.English }

    override suspend fun setAppLanguage(language: Language): Result<Unit> =
        dataStore.write { it[APP_LANGUAGE] = language.code }

    override suspend fun setTranslationLanguage(language: Language): Result<Unit> =
        dataStore.write { it[TRANSLATION_LANGUAGE] = language.code }

    private companion object {
        val APP_LANGUAGE = stringPreferencesKey("app_language")
        val TRANSLATION_LANGUAGE = stringPreferencesKey("translation_language")
    }
}
