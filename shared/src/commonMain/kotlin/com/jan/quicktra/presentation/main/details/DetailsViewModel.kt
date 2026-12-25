package com.jan.quicktra.presentation.main.details

import androidx.lifecycle.viewModelScope
import com.jan.quicktra.domain.repository.TranslationRepository
import com.jan.quicktra.presentation.base.BaseViewModel
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

class DetailsViewModel(
    private val translationId: Long,
    private val repository: TranslationRepository,
) : BaseViewModel<DetailsState, DetailsAction>(DetailsState()) {

    init {
        viewModelScope.launch {
            // Null once it is deleted, but the screen still shows it while it slides away.
            repository.translation(translationId).filterNotNull().collect { translation ->
                _state.update { it.copy(translation = translation) }
            }
        }
    }

    override fun onAction(action: DetailsAction) {
        when (action) {
            // Handled by the screen.
            DetailsAction.BackClicked -> Unit
            DetailsAction.DeleteClicked ->
                _state.update { it.copy(isConfirmingDelete = true, error = null) }
            DetailsAction.DeleteConfirmed -> delete()
            DetailsAction.DeleteDismissed -> _state.update { it.copy(isConfirmingDelete = false) }
            DetailsAction.NavigationHandled -> _state.update { it.copy(navigation = null) }
        }
    }

    private fun delete() {
        if (_state.value.isDeleting) return
        _state.update { it.copy(isDeleting = true, error = null) }

        viewModelScope.launch {
            repository.delete(translationId)
                // Still deleting as far as the button is concerned: there is nothing left to delete.
                .onSuccess {
                    _state.update {
                        it.copy(isConfirmingDelete = false, navigation = DetailsNavigation.Back)
                    }
                }
                .onFailure {
                    _state.update { it.copy(isDeleting = false, error = DetailsError.DeleteFailed) }
                }
        }
    }
}
