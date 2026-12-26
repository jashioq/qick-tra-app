package com.jan.quicktra.presentation.main.screen1

import androidx.lifecycle.viewModelScope
import com.jan.quicktra.domain.analytics.Analytics
import com.jan.quicktra.domain.analytics.AnalyticsEvent
import com.jan.quicktra.domain.model.Translation
import com.jan.quicktra.domain.repository.TranslationRepository
import com.jan.quicktra.presentation.base.BaseViewModel
import kotlin.time.Duration.Companion.seconds
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

// Holds a fast response back, so that the loading animation always shows for a while.
private val LOADING_TIME = 2.seconds..5.seconds

class Screen1ViewModel(
    private val repository: TranslationRepository,
    private val analytics: Analytics,
) : BaseViewModel<Screen1State, Screen1Action>(Screen1State()) {

    private var saved = emptyList<Translation>()

    init {
        viewModelScope.launch {
            repository.translations.collect { translations ->
                saved = translations
                // A new one is in the database before `translate` returns it. Showing it only then
                // keeps it from appearing before it can be revealed.
                _state.update { if (it.isTranslating) it else it.copy(translations = translations) }
            }
        }
    }

    override fun onAction(action: Screen1Action) {
        when (action) {
            is Screen1Action.TextChanged -> _state.update { it.copy(text = action.value) }
            Screen1Action.TranslateClicked -> translate()
            // The screen opens it.
            is Screen1Action.TranslationClicked -> trackClick(action.id)
            is Screen1Action.InputFocusChanged ->
                _state.update { it.copy(isInputFocused = action.isFocused) }
            Screen1Action.NewTranslationShown -> _state.update { it.copy(newTranslationId = null) }
        }
    }

    private fun trackClick(id: Long) {
        val translation = _state.value.translations.find { it.id == id } ?: return
        analytics.track(AnalyticsEvent.PhraseClicked(translation))
    }

    private fun translate() {
        if (!_state.value.canTranslate) return
        val text = _state.value.text.trim()
        _state.update { it.copy(isTranslating = true, error = null) }

        viewModelScope.launch {
            repository.translate(text, LOADING_TIME)
                .onSuccess { translation ->
                    _state.update {
                        it.copy(
                            text = "",
                            isTranslating = false,
                            translations = (listOf(translation) + saved).distinctBy { it.id },
                            newTranslationId = translation.id,
                        )
                    }
                }
                .onFailure {
                    _state.update {
                        it.copy(
                            isTranslating = false,
                            error = Screen1Error.TranslationFailed,
                            translations = saved,
                        )
                    }
                }
        }
    }
}
