package com.jan.quicktra.data

import app.cash.turbine.test
import com.jan.quicktra.data.repository.DataStoreSettingsRepository
import com.jan.quicktra.domain.model.Language
import com.jan.quicktra.fake.FakeDataStore
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest

class DataStoreSettingsRepositoryTest {

    private val dataStore = FakeDataStore()
    private val repository = DataStoreSettingsRepository(dataStore, phoneLanguageCode = "pl")

    @Test
    fun startsWithThePhonesLanguageAndTranslatesIntoEnglish() = runTest {
        assertEquals(Language.Polish, repository.appLanguage.first())
        assertEquals(Language.English, repository.translationLanguage.first())
    }

    @Test
    fun theTwoLanguagesAreIndependent() = runTest {
        repository.translationLanguage.test {
            assertEquals(Language.English, awaitItem())

            repository.setAppLanguage(Language.English)
            expectNoEvents()

            repository.setTranslationLanguage(Language.Polish)
            assertEquals(Language.Polish, awaitItem())
        }
        assertEquals(Language.English, repository.appLanguage.first())
    }

    @Test
    fun choicesAreStored() = runTest {
        repository.setAppLanguage(Language.English)
        repository.setTranslationLanguage(Language.Polish)

        val afterRestart = DataStoreSettingsRepository(dataStore, phoneLanguageCode = "pl")

        assertEquals(Language.English, afterRestart.appLanguage.first())
        assertEquals(Language.Polish, afterRestart.translationLanguage.first())
    }

    @Test
    fun aPhoneInAnotherLanguageGetsEnglish() {
        assertEquals(Language.Polish, Language.forPhone("pl"))
        assertEquals(Language.English, Language.forPhone("de"))
    }

    @Test
    fun aPhoneInALanguageOnlyForTranslationsStillGetsItForThose() = runTest {
        val german = DataStoreSettingsRepository(dataStore, phoneLanguageCode = "de")
        assertEquals(Language.German, german.phoneLanguage)
        assertEquals(Language.English, german.appLanguage.first())

        assertEquals(Language.English, DataStoreSettingsRepository(dataStore, "xx").phoneLanguage)
    }
}
