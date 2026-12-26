package com.jan.quicktra.presentation.onboarding

import com.jan.quicktra.domain.analytics.AnalyticsEvent
import com.jan.quicktra.domain.analytics.ErrorType
import com.jan.quicktra.domain.analytics.FailedAction
import com.jan.quicktra.domain.analytics.LaunchClock
import com.jan.quicktra.domain.analytics.Screen
import com.jan.quicktra.domain.analytics.ScreenTracker
import com.jan.quicktra.domain.model.Language
import com.jan.quicktra.fake.FakeAnalytics
import com.jan.quicktra.fake.FakeOnboardingRepository
import com.jan.quicktra.fake.FakeSettingsRepository
import com.jan.quicktra.presentation.MainDispatcherTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.seconds
import kotlin.time.TestTimeSource
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest

@OptIn(ExperimentalCoroutinesApi::class)
class OnboardingViewModelTest : MainDispatcherTest() {

    private val onboarding = FakeOnboardingRepository()
    private var settings = FakeSettingsRepository()
    private val analytics = FakeAnalytics()
    private val time = TestTimeSource()

    // Has analytics of its own, so that the events of the screen don't get in the way.
    private val tracker = ScreenTracker(FakeAnalytics(), time)

    private fun TestScope.viewModel() =
        OnboardingViewModel(onboarding, settings, analytics, tracker, LaunchClock(time)).also { advanceUntilIdle() }

    @Test
    fun startsWithTheLanguageOfThePhone() = runTest {
        // The app can't be in it, but translate into it.
        settings = FakeSettingsRepository(phoneLanguage = Language.German)

        assertEquals(OnboardingState(Language.German), viewModel().state.value)
        // Only a guess so far.
        assertEquals(Language.English, settings.translationLanguage.value)
    }

    @Test
    fun anotherLanguageIsChosenInTheSheet() = runTest {
        val viewModel = viewModel()

        viewModel.onAction(OnboardingAction.ChangeLanguageClicked)
        assertEquals(OnboardingState(Language.English, isLanguageSheetOpen = true), viewModel.state.value)
        viewModel.onAction(OnboardingAction.LanguageSheetDismissed)
        assertEquals(OnboardingState(Language.English), viewModel.state.value)

        viewModel.onAction(OnboardingAction.ChangeLanguageClicked)
        viewModel.onAction(OnboardingAction.LanguageClicked(Language.Japanese))
        assertEquals(OnboardingState(Language.Japanese), viewModel.state.value)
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
        val error = analytics.events.single() as AnalyticsEvent.Error
        assertEquals(FailedAction.FinishOnboarding to ErrorType.Storage, error.action to error.type)
        assertFalse(viewModel.state.value.isSaving)
        assertFalse(onboarding.isOnboardingFinished.first())
    }

    @Test
    fun reportsTheChoiceTheTimeAndEveryClick() = runTest {
        time += 1.seconds
        tracker.onForeground()
        tracker.onScreenShown(Screen.Onboarding)
        val viewModel = viewModel()

        time += 2.seconds
        viewModel.onAction(OnboardingAction.LanguageClicked(Language.Polish))
        time += 1.seconds
        viewModel.onAction(OnboardingAction.LanguageClicked(Language.English))
        viewModel.onAction(OnboardingAction.LanguageClicked(Language.Polish))
        time += 1.seconds
        viewModel.onAction(OnboardingAction.FinishClicked)
        // Comes too late to count.
        time += 9.seconds
        advanceUntilIdle()

        val event = analytics.events.single() as AnalyticsEvent.OnboardingFinished
        assertEquals("onboarding_finished", event.name)
        assertEquals(
            mapOf(
                "translation_language" to "pl",
                "preselected_language" to "en",
                "time_spent_ms" to 4_000L,
                // The clock of the launch starts with the ViewModel here, a second after the time does.
                "language_clicks" to listOf(
                    mapOf("language" to "pl", "since_launch_ms" to 2_000L),
                    mapOf("language" to "en", "since_launch_ms" to 3_000L),
                    mapOf("language" to "pl", "since_launch_ms" to 3_000L),
                ),
            ),
            event.properties,
        )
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
        viewModel.onAction(OnboardingAction.ChangeLanguageClicked)
        assertFalse(viewModel.state.value.isLanguageSheetOpen)
        advanceUntilIdle()

        assertEquals(1, onboarding.saveCount)
        assertEquals(Language.English, viewModel.state.value.language)
        assertEquals(Language.English, settings.translationLanguage.value)
    }
}
