package com.jan.quicktra.presentation.main.worddetails

import androidx.lifecycle.viewModelScope
import com.jan.quicktra.domain.repository.TranslationRepository
import com.jan.quicktra.presentation.base.BaseViewModel
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

class WordDetailsViewModel(
    word: String,
    repository: TranslationRepository,
) : BaseViewModel<WordDetailsState, WordDetailsAction>(WordDetailsState()) {

    init {
        viewModelScope.launch {
            repository.word(word).filterNotNull().collect { found ->
                _state.update { it.copy(word = found) }
            }
        }
    }

    override fun onAction(action: WordDetailsAction) {
        when (action) {
            // Handled by the screen.
            WordDetailsAction.BackClicked -> Unit
        }
    }
}
