package com.jan.quicktra.presentation.root

import app.cash.turbine.test
import com.jan.quicktra.domain.model.Language
import com.jan.quicktra.fake.FakeOnboardingRepository
import com.jan.quicktra.fake.FakeSettingsRepository
import com.jan.quicktra.presentation.MainDispatcherTest
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals

class RootViewModelTest : MainDispatcherTest() {

    @Test
    fun unfinishedOnboardingMapsToOnboardingThenMain() = runTest {
        val repository = FakeOnboardingRepository(isFinished = false)
        val viewModel = RootViewModel(repository, FakeSettingsRepository())

        viewModel.state.test {
            assertEquals(RootState.Loading, awaitItem())
            assertEquals(RootState.Onboarding, awaitItem())

            repository.setOnboardingFinished()
            assertEquals(RootState.Main, awaitItem())
        }
    }

    @Test
    fun finishedOnboardingMapsToMain() = runTest {
        val viewModel = RootViewModel(FakeOnboardingRepository(isFinished = true), FakeSettingsRepository())

        viewModel.state.test {
            assertEquals(RootState.Loading, awaitItem())
            assertEquals(RootState.Main, awaitItem())
        }
    }

    @Test
    fun appLanguageIsUnknownUntilItIsRead() = runTest {
        val settings = FakeSettingsRepository()
        val viewModel = RootViewModel(FakeOnboardingRepository(), settings)

        viewModel.appLanguage.test {
            assertEquals(null, awaitItem())
            assertEquals(Language.English, awaitItem())

            settings.setAppLanguage(Language.Polish)
            assertEquals(Language.Polish, awaitItem())
        }
    }
}
