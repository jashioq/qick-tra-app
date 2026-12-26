package com.jan.quicktra.presentation.onboarding.onboarding2

import androidx.lifecycle.viewModelScope
import com.jan.quicktra.domain.model.Language
import com.jan.quicktra.domain.repository.OnboardingRepository
import com.jan.quicktra.domain.repository.SettingsRepository
import com.jan.quicktra.presentation.base.BaseViewModel
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

class Onboarding2ViewModel(
    private val onboardingRepository: OnboardingRepository,
    private val settingsRepository: SettingsRepository,
) : BaseViewModel<Onboarding2State, Onboarding2Action>(Onboarding2State()) {

    init {
        viewModelScope.launch {
            // Nobody has chosen one yet, so this is the language of the phone: the best guess.
            val language = settingsRepository.appLanguage.first()
            _state.update { if (it.language == null) it.copy(language = language) else it }
        }
    }

    override fun onAction(action: Onboarding2Action) {
        when (action) {
            is Onboarding2Action.LanguageClicked ->
                _state.update { if (it.isSaving) it else it.copy(language = action.language) }

            Onboarding2Action.FinishClicked -> finishOnboarding()
        }
    }

    private fun finishOnboarding() {
        if (!_state.value.canFinish) return
        val language = _state.value.language ?: return
        _state.update { it.copy(isSaving = true, error = null) }

        viewModelScope.launch {
            // The flag goes last. No navigation on success: the root swaps because the flag changed.
            val isSaved = settingsRepository.setTranslationLanguage(language).isSuccess &&
                onboardingRepository.setOnboardingFinished().isSuccess
            if (!isSaved) {
                _state.update { it.copy(isSaving = false, error = Onboarding2Error.SaveFailed) }
            }
        }
    }
}
