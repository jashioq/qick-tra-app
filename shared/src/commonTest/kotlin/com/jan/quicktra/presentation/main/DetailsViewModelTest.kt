package com.jan.quicktra.presentation.main

import com.jan.quicktra.fake.FakeTranslationRepository
import com.jan.quicktra.presentation.MainDispatcherTest
import com.jan.quicktra.presentation.main.details.DetailsAction
import com.jan.quicktra.presentation.main.details.DetailsError
import com.jan.quicktra.presentation.main.details.DetailsNavigation
import com.jan.quicktra.presentation.main.details.DetailsViewModel
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.time.Duration.Companion.seconds
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest

@OptIn(ExperimentalCoroutinesApi::class)
class DetailsViewModelTest : MainDispatcherTest() {

    private val repository = FakeTranslationRepository()

    @Test
    fun showsTheTranslationWithTheId() = runTest {
        repository.translate("one", "en", 2.seconds..5.seconds)
        repository.translate("two", "en", 2.seconds..5.seconds)

        val viewModel = DetailsViewModel(translationId = 1, repository)
        runCurrent()

        assertEquals("ONE", viewModel.state.value.translation?.phrase)
    }

    @Test
    fun showsNothingForAnUnknownId() = runTest {
        val viewModel = DetailsViewModel(translationId = 9, repository)
        runCurrent()

        assertNull(viewModel.state.value.translation)
    }

    @Test
    fun deletesOnlyThisTranslationAndGoesBackStillShowingIt() = runTest {
        repository.translate("one", "en", 2.seconds..5.seconds)
        repository.translate("two", "en", 2.seconds..5.seconds)
        val viewModel = DetailsViewModel(translationId = 1, repository)
        runCurrent()

        viewModel.onAction(DetailsAction.DeleteClicked)
        runCurrent()

        assertEquals(listOf("TWO"), repository.translations.value.map { it.phrase })
        assertEquals(DetailsNavigation.Back, viewModel.state.value.navigation)
        assertEquals("ONE", viewModel.state.value.translation?.phrase)

        viewModel.onAction(DetailsAction.NavigationHandled)
        assertNull(viewModel.state.value.navigation)
    }

    @Test
    fun staysWithAnErrorIfDeletingFailsAndCanTryAgain() = runTest {
        repository.translate("one", "en", 2.seconds..5.seconds)
        val viewModel = DetailsViewModel(translationId = 1, repository)
        repository.failure = RuntimeException("disk full")

        viewModel.onAction(DetailsAction.DeleteClicked)
        runCurrent()
        assertEquals(DetailsError.DeleteFailed, viewModel.state.value.error)
        assertNull(viewModel.state.value.navigation)

        repository.failure = null
        viewModel.onAction(DetailsAction.DeleteClicked)
        runCurrent()
        assertNull(viewModel.state.value.error)
        assertEquals(DetailsNavigation.Back, viewModel.state.value.navigation)
    }
}
