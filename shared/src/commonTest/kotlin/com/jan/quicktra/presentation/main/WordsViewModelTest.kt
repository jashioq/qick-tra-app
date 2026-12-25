package com.jan.quicktra.presentation.main

import com.jan.quicktra.domain.model.TranslatedWord
import com.jan.quicktra.domain.model.Translation
import com.jan.quicktra.fake.FakeTranslationRepository
import com.jan.quicktra.presentation.MainDispatcherTest
import com.jan.quicktra.presentation.main.worddetails.WordDetailsViewModel
import com.jan.quicktra.presentation.main.words.WordsAction
import com.jan.quicktra.presentation.main.words.WordsViewModel
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.time.Instant
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest

@OptIn(ExperimentalCoroutinesApi::class)
class WordsViewModelTest : MainDispatcherTest() {

    private val repository = FakeTranslationRepository()

    private fun save(vararg words: Pair<String, String>) {
        val translation = Translation(
            id = repository.translations.value.size + 1L,
            sourceText = "",
            targetLanguage = "en",
            phrase = "",
            translation = "",
            words = words.map { (word, meaning) -> TranslatedWord(word, "", meaning, "") },
            explanation = "",
            createdAt = Instant.fromEpochMilliseconds(0),
        )
        repository.translations.value = listOf(translation) + repository.translations.value
    }

    private fun WordsViewModel.shown() = state.value.words.map { it.word }

    @Test
    fun showsEveryWordOnceNewestFirst() = runTest {
        save("駅" to "station", "は" to "is")
        save("水" to "water", "は" to "topic marker")
        val viewModel = WordsViewModel(repository)
        runCurrent()

        assertEquals(listOf("水", "は", "駅"), viewModel.shown())
    }

    @Test
    fun filtersByTheQueryAlsoWhenWordsAreAdded() = runTest {
        save("駅" to "station", "水" to "water")
        val viewModel = WordsViewModel(repository)
        runCurrent()

        viewModel.onAction(WordsAction.QueryChanged("statoin"))
        assertEquals(listOf("駅"), viewModel.shown())

        save("駅長" to "station master", "何" to "what")
        runCurrent()
        assertEquals(setOf("駅", "駅長"), viewModel.shown().toSet())

        viewModel.onAction(WordsAction.QueryChanged(""))
        assertEquals(4, viewModel.shown().size)
    }

    @Test
    fun showsNothingIfNothingMatches() = runTest {
        save("駅" to "station")
        val viewModel = WordsViewModel(repository)
        runCurrent()

        viewModel.onAction(WordsAction.QueryChanged("xylophone"))
        assertEquals(emptyList(), viewModel.shown())
    }

    @Test
    fun detailsShowTheWord() = runTest {
        save("駅" to "station", "水" to "water")
        val viewModel = WordDetailsViewModel("水", repository)
        runCurrent()

        assertEquals("water", viewModel.state.value.word?.meaning)
    }
}
