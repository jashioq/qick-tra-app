package com.jan.quicktra.presentation.main.words

import androidx.lifecycle.viewModelScope
import com.jan.quicktra.domain.analytics.Analytics
import com.jan.quicktra.domain.analytics.AnalyticsEvent
import com.jan.quicktra.domain.model.isSameWordAs
import com.jan.quicktra.domain.model.sourceOf
import com.jan.quicktra.domain.repository.TranslationRepository
import com.jan.quicktra.presentation.base.BaseViewModel
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

class WordsViewModel(
    private val repository: TranslationRepository,
    private val analytics: Analytics,
) : BaseViewModel<WordsState, WordsAction>(WordsState()) {

    private var search = WordSearch(emptyList())

    init {
        viewModelScope.launch {
            repository.words.collect { words ->
                search = WordSearch(words)
                _state.update { it.copy(words = search.find(it.query)) }
            }
        }
    }

    override fun onAction(action: WordsAction) {
        when (action) {
            is WordsAction.QueryChanged ->
                _state.update { it.copy(query = action.value, words = search.find(action.value)) }
            is WordsAction.InputFocusChanged ->
                _state.update { it.copy(isInputFocused = action.isFocused) }
            // The screen opens it.
            is WordsAction.WordClicked -> trackClick(action.word)
        }
    }

    private fun trackClick(clicked: String) {
        val word = _state.value.words.find { it.isSameWordAs(clicked) } ?: return
        viewModelScope.launch {
            val source = repository.translations.first().sourceOf(clicked)
            analytics.track(AnalyticsEvent.WordClicked(word, source))
        }
    }
}
