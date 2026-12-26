package com.jan.quicktra.presentation.main

import com.jan.quicktra.domain.analytics.AnalyticsEvent
import com.jan.quicktra.domain.model.Language
import com.jan.quicktra.fake.FakeAnalytics
import com.jan.quicktra.fake.FakeOnboardingRepository
import com.jan.quicktra.fake.FakeSettingsRepository
import com.jan.quicktra.presentation.MainDispatcherTest
import com.jan.quicktra.presentation.main.settings.LanguageSetting
import com.jan.quicktra.presentation.main.settings.SettingsAction
import com.jan.quicktra.presentation.main.settings.SettingsError
import com.jan.quicktra.presentation.main.settings.SettingsSheet
import com.jan.quicktra.presentation.main.settings.SettingsViewModel
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest

@OptIn(ExperimentalCoroutinesApi::class)
class SettingsViewModelTest : MainDispatcherTest() {

    private val repository = FakeSettingsRepository()
    private val onboarding = FakeOnboardingRepository(isFinished = true)
    private val analytics = FakeAnalytics()
    private val viewModel by lazy { SettingsViewModel(repository, onboarding, analytics, isDebugBuild = true) }
    private val state get() = viewModel.state.value

    private fun TestScope.act(action: SettingsAction) {
        viewModel.onAction(action)
        runCurrent()
    }

    @Test
    fun showsBothLanguages() = runTest {
        repository.setTranslationLanguage(Language.Polish)
        viewModel
        runCurrent()

        assertEquals(Language.English, state.language(LanguageSetting.App))
        assertEquals(Language.Polish, state.language(LanguageSetting.Translation))
    }

    @Test
    fun theSheetKeepsWhatItShowsWhileItCloses() = runTest {
        assertFalse(state.isSheetOpen)

        act(SettingsAction.InfoClicked(LanguageSetting.App))
        assertTrue(state.isSheetOpen)
        assertEquals(SettingsSheet.Info(LanguageSetting.App), state.sheet)

        act(SettingsAction.SheetDismissed)
        assertFalse(state.isSheetOpen)
        assertEquals(SettingsSheet.Info(LanguageSetting.App), state.sheet)
    }

    @Test
    fun choosingALanguageStoresItForThatSettingAndClosesTheSheet() = runTest {
        act(SettingsAction.SettingClicked(LanguageSetting.Translation))
        assertEquals(SettingsSheet.Picker(LanguageSetting.Translation), state.sheet)

        act(SettingsAction.LanguageClicked(LanguageSetting.Translation, Language.Polish))

        assertFalse(state.isSheetOpen)
        assertEquals(Language.Polish, repository.translationLanguage.value)
        assertEquals(Language.Polish, state.translationLanguage)
        assertEquals(Language.English, repository.appLanguage.value)
    }

    @Test
    fun choosingTheAppLanguageLeavesTranslationsAlone() = runTest {
        act(SettingsAction.LanguageClicked(LanguageSetting.App, Language.Polish))

        assertEquals(Language.Polish, repository.appLanguage.value)
        assertEquals(Language.English, repository.translationLanguage.value)
    }

    @Test
    fun aFailedSaveKeepsTheSheetOpenWithAnError() = runTest {
        repository.failure = RuntimeException("disk full")
        act(SettingsAction.SettingClicked(LanguageSetting.App))
        act(SettingsAction.LanguageClicked(LanguageSetting.App, Language.Polish))

        assertTrue(state.isSheetOpen)
        assertEquals(SettingsError.SaveFailed, state.error)
        assertEquals(Language.English, state.appLanguage)

        repository.failure = null
        act(SettingsAction.LanguageClicked(LanguageSetting.App, Language.Polish))
        assertNull(state.error)
        assertFalse(state.isSheetOpen)
    }

    @Test
    fun onlyAnActualChangeIsReported() = runTest {
        viewModel
        runCurrent()

        act(SettingsAction.LanguageClicked(LanguageSetting.App, Language.English))
        assertEquals(emptyList(), analytics.events)

        act(SettingsAction.LanguageClicked(LanguageSetting.App, Language.Polish))
        assertEquals(
            listOf<AnalyticsEvent>(AnalyticsEvent.SettingChanged("app_language", oldValue = "en", newValue = "pl")),
            analytics.events,
        )
    }

    @Test
    fun aDebugBuildCanResetTheOnboarding() = runTest {
        assertTrue(state.canResetOnboarding)
        act(SettingsAction.ResetOnboardingClicked)
        assertFalse(onboarding.isOnboardingFinished.first())
    }

    @Test
    fun noOtherBuildCan() = runTest {
        val viewModel = SettingsViewModel(repository, onboarding, analytics, isDebugBuild = false)
        assertFalse(viewModel.state.value.canResetOnboarding)

        viewModel.onAction(SettingsAction.ResetOnboardingClicked)
        runCurrent()
        assertTrue(onboarding.isOnboardingFinished.first())
    }
}
