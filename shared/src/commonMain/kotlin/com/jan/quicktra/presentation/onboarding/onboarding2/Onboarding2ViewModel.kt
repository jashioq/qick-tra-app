package com.jan.quicktra.presentation.onboarding.onboarding2

import androidx.lifecycle.viewModelScope
import com.jan.quicktra.domain.repository.OnboardingRepository
import com.jan.quicktra.presentation.base.BaseViewModel
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

class Onboarding2ViewModel(
    private val repository: OnboardingRepository,
) : BaseViewModel<Onboarding2State, Onboarding2Action>(Onboarding2State()) {

    override fun onAction(action: Onboarding2Action) {
        when (action) {
            Onboarding2Action.FinishClicked -> finishOnboarding()
        }
    }

    private fun finishOnboarding() {
        if (_state.value.isSaving) return
        _state.update { it.copy(isSaving = true, error = null) }

        viewModelScope.launch {
            // No navigation on success: the root swaps because the stored flag changed.
            repository.setOnboardingFinished().onFailure {
                _state.update { it.copy(isSaving = false, error = Onboarding2Error.SaveFailed) }
            }
        }
    }
}
