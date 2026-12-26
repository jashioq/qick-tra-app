package com.jan.quicktra.presentation.onboarding

import androidx.lifecycle.viewModelScope
import com.jan.quicktra.domain.analytics.Analytics
import com.jan.quicktra.domain.analytics.AnalyticsEvent
import com.jan.quicktra.domain.analytics.ErrorType
import com.jan.quicktra.domain.analytics.FailedAction
import com.jan.quicktra.domain.analytics.LaunchClock
import com.jan.quicktra.domain.analytics.ScreenTracker
import com.jan.quicktra.domain.model.Language
import com.jan.quicktra.domain.repository.OnboardingRepository
import com.jan.quicktra.domain.repository.SettingsRepository
import com.jan.quicktra.presentation.base.BaseViewModel
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

class OnboardingViewModel(
    private val onboardingRepository: OnboardingRepository,
    private val settingsRepository: SettingsRepository,
    private val analytics: Analytics,
    private val screenTracker: ScreenTracker,
    private val launchClock: LaunchClock,
) : BaseViewModel<OnboardingState, OnboardingAction>(OnboardingState()) {

    /** The language of the phone, which was chosen before any click. */
    private var preselectedLanguage: Language? = null
    private val clicks = mutableListOf<AnalyticsEvent.LanguageClick>()

    init {
        viewModelScope.launch {
            // Nobody has chosen one yet, so this is the language of the phone: the best guess.
            val language = settingsRepository.appLanguage.first()
            preselectedLanguage = language
            _state.update { if (it.language == null) it.copy(language = language) else it }
        }
    }

    override fun onAction(action: OnboardingAction) {
        when (action) {
            is OnboardingAction.LanguageClicked -> choose(action.language)

            OnboardingAction.FinishClicked -> finishOnboarding()
        }
    }

    private fun choose(language: Language) {
        if (_state.value.isSaving) return
        clicks += AnalyticsEvent.LanguageClick(language, launchClock.sinceLaunch)
        _state.update { it.copy(language = language) }
    }

    private fun finishOnboarding() {
        if (!_state.value.canFinish) return
        val language = _state.value.language ?: return
        // Read now: once the flag is stored, the main screens are already coming in.
        val timeSpent = screenTracker.timeOnScreen
        _state.update { it.copy(isSaving = true, error = null) }

        viewModelScope.launch {
            // The flag goes last. No navigation on success: the root swaps because the flag changed.
            settingsRepository.setTranslationLanguage(language)
                .let { saved -> if (saved.isSuccess) onboardingRepository.setOnboardingFinished() else saved }
                .onSuccess {
                    analytics.track(
                        AnalyticsEvent.OnboardingFinished(language, preselectedLanguage, timeSpent, clicks.toList()),
                    )
                }
                .onFailure { cause ->
                    _state.update { it.copy(isSaving = false, error = OnboardingError.SaveFailed) }
                    analytics.track(
                        AnalyticsEvent.Error(FailedAction.FinishOnboarding, ErrorType.Storage, cause),
                    )
                }
        }
    }
}
