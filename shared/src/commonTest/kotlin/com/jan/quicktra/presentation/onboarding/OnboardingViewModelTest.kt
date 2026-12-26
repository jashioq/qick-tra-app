package com.jan.quicktra.presentation.onboarding

import com.jan.quicktra.domain.model.Language
import com.jan.quicktra.fake.FakeOnboardingRepository
import com.jan.quicktra.fake.FakeSettingsRepository
import com.jan.quicktra.presentation.MainDispatcherTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest

@OptIn(ExperimentalCoroutinesApi::class)
class OnboardingViewModelTest : MainDispatcherTest() {

    private val onboarding = FakeOnboardingRepository()
    private val settings = FakeSettingsRepository()

    private fun TestScope.viewModel() =
        OnboardingViewModel(onboarding, settings).also { advanceUntilIdle() }

    @Test
    fun startsWithTheLanguageOfThePhone() = runTest {
        settings.appLanguage.value = Language.Polish

        assertEquals(OnboardingState(Language.Polish), viewModel().state.value)
        // Only a guess so far.
        assertEquals(Language.English, settings.translationLanguage.value)
    }

    @Test
    fun finishStoresTheChosenLanguageAndTheFlagAndStaysSaving() = runTest {
        val viewModel = viewModel()

        viewModel.onAction(OnboardingAction.LanguageClicked(Language.Polish))
        assertEquals(OnboardingState(Language.Polish), viewModel.state.value)

        viewModel.onAction(OnboardingAction.FinishClicked)
        advanceUntilIdle()
        assertEquals(OnboardingState(Language.Polish, isSaving = true), viewModel.state.value)
        assertEquals(Language.Polish, settings.translationLanguage.value)
        assertTrue(onboarding.isOnboardingFinished.first())
    }

    @Test
    fun theOnboardingIsNotFinishedIfTheLanguageCannotBeSaved() = runTest {
        settings.failure = RuntimeException("disk full")
        val viewModel = viewModel()

        viewModel.onAction(OnboardingAction.FinishClicked)
        advanceUntilIdle()

        assertEquals(OnboardingError.SaveFailed, viewModel.state.value.error)
        assertFalse(viewModel.state.value.isSaving)
        assertFalse(onboarding.isOnboardingFinished.first())
    }

    @Test
    fun retryAfterFailureClearsError() = runTest {
        onboarding.failure = RuntimeException("disk full")
        val viewModel = viewModel()
        viewModel.onAction(OnboardingAction.FinishClicked)
        advanceUntilIdle()
        assertEquals(OnboardingError.SaveFailed, viewModel.state.value.error)

        onboarding.failure = null
        viewModel.onAction(OnboardingAction.FinishClicked)
        advanceUntilIdle()

        assertEquals(OnboardingState(Language.English, isSaving = true), viewModel.state.value)
        assertTrue(onboarding.isOnboardingFinished.first())
    }

    @Test
    fun clicksWhileSavingAreIgnored() = runTest {
        val viewModel = viewModel()

        viewModel.onAction(OnboardingAction.FinishClicked)
        viewModel.onAction(OnboardingAction.FinishClicked)
        viewModel.onAction(OnboardingAction.LanguageClicked(Language.Polish))
        advanceUntilIdle()

        assertEquals(1, onboarding.saveCount)
        assertEquals(Language.English, viewModel.state.value.language)
        assertEquals(Language.English, settings.translationLanguage.value)
    }
}
