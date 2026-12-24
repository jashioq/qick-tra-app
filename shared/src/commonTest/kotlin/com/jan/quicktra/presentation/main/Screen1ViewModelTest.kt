package com.jan.quicktra.presentation.main

import androidx.compose.ui.geometry.Offset
import com.jan.quicktra.fake.FakeTranslationRepository
import com.jan.quicktra.presentation.MainDispatcherTest
import com.jan.quicktra.presentation.main.screen1.Screen1Action
import com.jan.quicktra.presentation.main.screen1.Screen1Error
import com.jan.quicktra.presentation.main.screen1.Screen1ViewModel
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest

@OptIn(ExperimentalCoroutinesApi::class)
class Screen1ViewModelTest : MainDispatcherTest() {

    private val repository = FakeTranslationRepository()
    private val viewModel by lazy { Screen1ViewModel(repository) }

    private val plate = Offset(0.5f, 0.2f)

    private fun type(text: String) = viewModel.onAction(Screen1Action.TextChanged(text))

    private fun click(center: Offset = plate) =
        viewModel.onAction(Screen1Action.TranslateClicked(center))

    private fun TestScope.advance(millis: Long) {
        advanceTimeBy(millis)
        runCurrent()
    }

    private val state get() = viewModel.state.value

    @Test
    fun savedTranslationsAreShown() = runTest {
        repository.translate("saved", "en")

        viewModel
        runCurrent()

        assertEquals(listOf("SAVED"), state.translations.map { it.phrase })
    }

    @Test
    fun canTranslateOnlyWithText() = runTest {
        assertFalse(state.canTranslate)
        type("  ")
        assertFalse(state.canTranslate)
        type("hai")
        assertTrue(state.canTranslate)
    }

    @Test
    fun clickWithoutTextIsIgnored() = runTest {
        click()
        runCurrent()

        assertTrue(repository.requests.isEmpty())
        assertNull(state.litPlate)
    }

    @Test
    fun clickTranslatesShowsThePhraseAndClearsTheText() = runTest {
        type(" hai ")
        click()
        runCurrent()
        assertTrue(state.isTranslating)
        assertFalse(state.canTranslate)

        advance(FakeTranslationRepository.DURATION_MILLIS)

        assertEquals(listOf("hai" to "en"), repository.requests)
        assertEquals(listOf("HAI"), state.translations.map { it.phrase })
        assertEquals("", state.text)
        assertFalse(state.isTranslating)
    }

    @Test
    fun savedTranslationIsHeldBackUntilTheRequestIsDone() = runTest {
        repository.translate("saved", "en")
        type("hai")
        runCurrent()
        click()
        runCurrent()

        // Saved, but not returned yet.
        repository.translations.value = repository.translations.value.let { listOf(it[0].copy(id = 9)) + it }
        runCurrent()

        assertEquals(listOf(1L), state.translations.map { it.id })
    }

    @Test
    fun staysBusyUntilTheNewTranslationIsShown() = runTest {
        type("hai")
        click()
        advance(FakeTranslationRepository.DURATION_MILLIS)
        type("iie")
        assertEquals(state.translations.first().id, state.newTranslationId)
        assertFalse(state.canTranslate)

        viewModel.onAction(Screen1Action.NewTranslationShown)

        assertNull(state.newTranslationId)
        assertTrue(state.canTranslate)
    }

    @Test
    fun clickWhileTranslatingIsIgnored() = runTest {
        type("hai")
        click()
        click()
        advance(FakeTranslationRepository.DURATION_MILLIS)

        assertEquals(1, repository.requests.size)
    }

    @Test
    fun failureShowsAnErrorAndKeepsTheTextForARetry() = runTest {
        repository.failure = RuntimeException("offline")
        type("hai")
        click()
        advance(FakeTranslationRepository.DURATION_MILLIS)
        assertEquals(Screen1Error.TranslationFailed, state.error)
        assertEquals("hai", state.text)
        assertTrue(state.canTranslate)

        repository.failure = null
        click()
        assertNull(state.error)
        advance(FakeTranslationRepository.DURATION_MILLIS)
        assertEquals(listOf("HAI"), state.translations.map { it.phrase })
    }

    @Test
    fun aClickLightsUpThePlateForFiveSeconds() = runTest {
        type("hai")
        click()

        advance(4_999)
        assertEquals(plate, state.litPlate)
        advance(1)
        assertNull(state.litPlate)
    }

    @Test
    fun anotherClickStartsTheTimeOver() = runTest {
        type("hai")
        click()
        advance(4_000)
        viewModel.onAction(Screen1Action.NewTranslationShown)
        type("iie")
        click()

        advance(4_999)
        assertEquals(plate, state.litPlate)
        advance(1)
        assertNull(state.litPlate)
    }
}
