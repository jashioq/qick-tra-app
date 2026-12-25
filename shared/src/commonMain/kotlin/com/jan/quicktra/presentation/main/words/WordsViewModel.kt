package com.jan.quicktra.presentation.main.words

import androidx.lifecycle.viewModelScope
import com.jan.quicktra.domain.repository.TranslationRepository
import com.jan.quicktra.presentation.base.BaseViewModel
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

class WordsViewModel(
    repository: TranslationRepository,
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
            // Handled by the screen.
            is WordsAction.WordClicked -> Unit
        }
    }
}
