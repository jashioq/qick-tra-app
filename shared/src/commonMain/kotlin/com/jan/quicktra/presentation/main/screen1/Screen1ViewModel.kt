package com.jan.quicktra.presentation.main.screen1

import androidx.compose.ui.geometry.Offset
import androidx.lifecycle.viewModelScope
import com.jan.quicktra.domain.repository.TranslationRepository
import com.jan.quicktra.presentation.base.BaseViewModel
import kotlin.time.Duration.Companion.seconds
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

private val LIT_DURATION = 5.seconds

// Fixed until there is a way to choose it.
private const val TARGET_LANGUAGE = "en"

class Screen1ViewModel(
    private val repository: TranslationRepository,
) : BaseViewModel<Screen1State, Screen1Action>(Screen1State()) {

    private var timer: Job? = null

    init {
        viewModelScope.launch {
            repository.translations.collect { translations ->
                _state.update { it.copy(translations = translations) }
            }
        }
    }

    override fun onAction(action: Screen1Action) {
        when (action) {
            is Screen1Action.TextChanged -> _state.update { it.copy(text = action.value) }
            is Screen1Action.TranslateClicked -> translate(action.center)
        }
    }

    private fun translate(plate: Offset) {
        if (!_state.value.canTranslate) return
        val text = _state.value.text
        _state.update { it.copy(isTranslating = true, error = null) }
        lightUp(plate)

        viewModelScope.launch {
            repository.translate(text.trim(), TARGET_LANGUAGE)
                .onSuccess {
                    _state.update {
                        // Keep what was typed in the meantime.
                        it.copy(isTranslating = false, text = if (it.text == text) "" else it.text)
                    }
                }
                .onFailure {
                    _state.update {
                        it.copy(isTranslating = false, error = Screen1Error.TranslationFailed)
                    }
                }
        }
    }

    private fun lightUp(plate: Offset) {
        // Another click starts the time over.
        timer?.cancel()
        _state.update { it.copy(litPlate = plate) }
        timer = viewModelScope.launch {
            delay(LIT_DURATION)
            _state.update { it.copy(litPlate = null) }
        }
    }
}
