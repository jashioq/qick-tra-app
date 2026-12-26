package com.jan.quicktra.presentation.root

import app.cash.turbine.test
import com.jan.quicktra.domain.analytics.ScreenTracker
import com.jan.quicktra.domain.model.AppConfig
import com.jan.quicktra.domain.model.AppUpdate
import com.jan.quicktra.domain.model.Language
import com.jan.quicktra.fake.FakeAnalytics
import com.jan.quicktra.fake.FakeConfigRepository
import com.jan.quicktra.fake.FakeOnboardingRepository
import com.jan.quicktra.fake.FakeSettingsRepository
import com.jan.quicktra.presentation.MainDispatcherTest
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.currentTime
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.time.Clock
import kotlin.time.Duration
import kotlin.time.Duration.Companion.hours
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Duration.Companion.seconds
import kotlin.time.Instant

@OptIn(ExperimentalCoroutinesApi::class)
class RootViewModelTest : MainDispatcherTest() {

    private val config = FakeConfigRepository()

    private fun TestScope.viewModel(
        onboarding: FakeOnboardingRepository,
        settings: FakeSettingsRepository = FakeSettingsRepository(),
    ) = RootViewModel(onboarding, settings, config, ScreenTracker(FakeAnalytics()), appVersion = "1.1", clock = testClock())

    /** Starts at zero and goes on with the virtual time. */
    private fun TestScope.testClock() = object : Clock {
        override fun now() = Instant.fromEpochMilliseconds(currentTime)
    }

    @Test
    fun unfinishedOnboardingMapsToOnboardingThenMain() = runTest {
        val repository = FakeOnboardingRepository(isFinished = false)
        val viewModel = viewModel(repository)

        viewModel.state.test {
            assertEquals(RootState.Loading, awaitItem())
            assertEquals(RootState.Onboarding, awaitItem())

            repository.setOnboardingFinished()
            assertEquals(RootState.Main, awaitItem())
        }
    }

    @Test
    fun finishedOnboardingMapsToMain() = runTest {
        val viewModel = viewModel(FakeOnboardingRepository(isFinished = true))

        viewModel.state.test {
            assertEquals(RootState.Loading, awaitItem())
            assertEquals(RootState.Main, awaitItem())
        }
    }

    @Test
    fun appLanguageIsUnknownUntilItIsRead() = runTest {
        val settings = FakeSettingsRepository()
        val viewModel = viewModel(FakeOnboardingRepository(), settings)

        viewModel.appLanguage.test {
            assertEquals(null, awaitItem())
            assertEquals(Language.English, awaitItem())

            settings.setAppLanguage(Language.Polish)
            assertEquals(Language.Polish, awaitItem())
        }
    }

    private fun update(vararg versions: String, show: Duration = Duration.ZERO, force: Duration = Duration.ZERO) =
        AppConfig(AppUpdate(versions.toList(), showFrom = EPOCH + show, forceFrom = EPOCH + force))

    private fun setConfig(new: AppConfig) {
        config.config.value = new
        config.remote = new
    }

    /** With the start of the app, which loads the config. */
    private fun TestScope.started(settings: FakeSettingsRepository = FakeSettingsRepository()) =
        viewModel(FakeOnboardingRepository(isFinished = true), settings).also { viewModel ->
            backgroundScope.launch { viewModel.state.collect {} }
            viewModel.onForeground()
            runCurrent()
        }

    private fun TestScope.advance(time: Duration) {
        advanceTimeBy(time)
        runCurrent()
    }

    @Test
    fun onlyTheChosenVersionsHaveToBeUpdatedUntilThatIsTakenBack() = runTest {
        val viewModel = started()

        setConfig(update("1.0", "1.1.1"))
        runCurrent()
        assertEquals(RootState.Main, viewModel.state.value)

        setConfig(update("1.0", "1.1"))
        runCurrent()
        assertEquals(FORCED, viewModel.state.value)

        setConfig(AppConfig())
        runCurrent()
        assertEquals(RootState.Main, viewModel.state.value)
        viewModel.onBackground()
    }

    @Test
    fun withTheSameTimesItIsForcedAtThatVeryMoment() = runTest {
        setConfig(update("1.1", show = 95.5.seconds, force = 95.5.seconds))
        val viewModel = started()

        advance(95_499.milliseconds)
        assertEquals(RootState.Main, viewModel.state.value)
        advance(1.milliseconds)
        assertEquals(FORCED, viewModel.state.value)
        viewModel.onBackground()
    }

    @Test
    fun anUpdateCanBePutOffUntilItIsForced() = runTest {
        setConfig(update("1.1", force = 1.hours))
        val viewModel = started()
        assertEquals(OFFERED, viewModel.state.value)

        viewModel.onUpdatePutOff()
        advance(59.minutes)
        assertEquals(RootState.Main, viewModel.state.value)

        advance(1.minutes)
        assertEquals(FORCED, viewModel.state.value)
        viewModel.onUpdatePutOff()
        runCurrent()
        assertEquals(FORCED, viewModel.state.value)
        viewModel.onBackground()
    }

    @Test
    fun anUpdateThatIsStillShownTurnsIntoAForcedOne() = runTest {
        setConfig(update("1.1", force = 1.minutes))
        val viewModel = started()
        advance(59.seconds)
        assertEquals(OFFERED, viewModel.state.value)
        advance(1.seconds)
        assertEquals(FORCED, viewModel.state.value)
        viewModel.onBackground()
    }

    @Test
    fun anUpdateIsOfferedOnlyWhenTheAppStarts() = runTest {
        setConfig(update("1.1", show = 1.minutes, force = 1.hours))
        val viewModel = started()
        advance(2.minutes)
        // Its time has come, but the app is in use.
        assertEquals(RootState.Main, viewModel.state.value)
        viewModel.onBackground()
        viewModel.onForeground()
        runCurrent()
        assertEquals(RootState.Main, viewModel.state.value)
        viewModel.onBackground()

        val next = started()
        assertEquals(OFFERED, next.state.value)
        next.onBackground()
    }

    @Test
    fun anUpdateThatIsOnlyLoadedDuringTheStartIsOfferedToo() = runTest {
        config.remote = update("1.1", force = 1.hours)
        val viewModel = started()
        assertEquals(OFFERED, viewModel.state.value)
        advance(1.minutes)
        assertEquals(OFFERED, viewModel.state.value)
        viewModel.onBackground()
    }

    @Test
    fun theConfigIsLoadedAgainAndAgainWhileTheAppIsOpen() = runTest {
        val viewModel = started()

        config.remote = update("1.1")
        advance(5.minutes)
        assertEquals(FORCED, viewModel.state.value)

        viewModel.onBackground()
        config.remote = AppConfig()
        advance(1.hours)
        assertEquals(FORCED, viewModel.state.value)

        viewModel.onForeground()
        runCurrent()
        assertEquals(RootState.Main, viewModel.state.value)
        viewModel.onBackground()
    }

    @Test
    fun theUpdateComesBeforeTheOnboarding() = runTest {
        setConfig(update("1.1"))

        viewModel(FakeOnboardingRepository(isFinished = false)).state.test {
            assertEquals(RootState.Loading, awaitItem())
            assertEquals(FORCED, awaitItem())
        }
    }

    @Test
    fun theTextsOfTheConfigReplaceTheUsualOnesOnlyInTheirLanguage() = runTest {
        val update = update("1.1").update!!
        setConfig(AppConfig(update.copy(header = mapOf("en" to "Header"), details = mapOf("pl" to "Opis", "en" to " "))))
        val settings = FakeSettingsRepository()
        val viewModel = started(settings)
        assertEquals(RootState.Update(isForced = true, header = "Header"), viewModel.state.value)

        settings.setAppLanguage(Language.Polish)
        runCurrent()
        assertEquals(RootState.Update(isForced = true, details = "Opis"), viewModel.state.value)
        viewModel.onBackground()
    }

    private companion object {
        val EPOCH = Instant.fromEpochMilliseconds(0)
        val OFFERED = RootState.Update(isForced = false)
        val FORCED = RootState.Update(isForced = true)
    }
}
