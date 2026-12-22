package com.jan.quicktra.presentation.onboarding

import app.cash.turbine.test
import com.jan.quicktra.fake.FakeOnboardingRepository
import com.jan.quicktra.presentation.MainDispatcherTest
import com.jan.quicktra.presentation.onboarding.onboarding2.Onboarding2Action
import com.jan.quicktra.presentation.onboarding.onboarding2.Onboarding2Error
import com.jan.quicktra.presentation.onboarding.onboarding2.Onboarding2State
import com.jan.quicktra.presentation.onboarding.onboarding2.Onboarding2ViewModel
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

@OptIn(ExperimentalCoroutinesApi::class)
class Onboarding2ViewModelTest : MainDispatcherTest() {

    private val repository = FakeOnboardingRepository()

    @Test
    fun finishSuccessStoresFlagAndStaysSaving() = runTest {
        val viewModel = Onboarding2ViewModel(repository)

        viewModel.state.test {
            assertEquals(Onboarding2State(), awaitItem())

            viewModel.onAction(Onboarding2Action.FinishClicked)
            assertEquals(Onboarding2State(isSaving = true), awaitItem())

            advanceUntilIdle()
            expectNoEvents()
        }
        assertTrue(repository.isOnboardingFinished.first())
    }

    @Test
    fun finishFailureShowsError() = runTest {
        repository.failure = RuntimeException("disk full")
        val viewModel = Onboarding2ViewModel(repository)

        viewModel.state.test {
            assertEquals(Onboarding2State(), awaitItem())

            viewModel.onAction(Onboarding2Action.FinishClicked)
            assertEquals(Onboarding2State(isSaving = true), awaitItem())
            assertEquals(Onboarding2State(error = Onboarding2Error.SaveFailed), awaitItem())
        }
        assertFalse(repository.isOnboardingFinished.first())
    }

    @Test
    fun retryAfterFailureClearsError() = runTest {
        repository.failure = RuntimeException("disk full")
        val viewModel = Onboarding2ViewModel(repository)
        viewModel.onAction(Onboarding2Action.FinishClicked)
        advanceUntilIdle()

        repository.failure = null
        viewModel.onAction(Onboarding2Action.FinishClicked)
        advanceUntilIdle()

        assertEquals(Onboarding2State(isSaving = true), viewModel.state.value)
        assertTrue(repository.isOnboardingFinished.first())
    }

    @Test
    fun finishWhileSavingIsIgnored() = runTest {
        val viewModel = Onboarding2ViewModel(repository)

        viewModel.onAction(Onboarding2Action.FinishClicked)
        viewModel.onAction(Onboarding2Action.FinishClicked)
        advanceUntilIdle()

        assertEquals(1, repository.saveCount)
    }
}
