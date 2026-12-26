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
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

class OnboardingViewModel(
    private val onboardingRepository: OnboardingRepository,
    private val settingsRepository: SettingsRepository,
    private val analytics: Analytics,
    private val screenTracker: ScreenTracker,
    private val launchClock: LaunchClock,
) : BaseViewModel<OnboardingState, OnboardingAction>(OnboardingState(settingsRepository.phoneLanguage)) {

    private val clicks = mutableListOf<AnalyticsEvent.LanguageClick>()

    override fun onAction(action: OnboardingAction) {
        when (action) {
            OnboardingAction.ChangeLanguageClicked ->
                _state.update { if (it.isSaving) it else it.copy(isLanguageSheetOpen = true) }

            OnboardingAction.LanguageSheetDismissed -> _state.update { it.copy(isLanguageSheetOpen = false) }

            is OnboardingAction.LanguageClicked -> choose(action.language)

            OnboardingAction.FinishClicked -> finishOnboarding()
        }
    }

    private fun choose(language: Language) {
        if (_state.value.isSaving) return
        clicks += AnalyticsEvent.LanguageClick(language, launchClock.sinceLaunch)
        _state.update { it.copy(language = language, isLanguageSheetOpen = false) }
    }

    private fun finishOnboarding() {
        if (_state.value.isSaving) return
        val language = _state.value.language
        // Read now: once the flag is stored, the main screens are already coming in.
        val timeSpent = screenTracker.timeOnScreen
        _state.update { it.copy(isSaving = true, error = null) }

        viewModelScope.launch {
            // The flag goes last. No navigation on success: the root swaps because the flag changed.
            settingsRepository.setTranslationLanguage(language)
                .let { saved -> if (saved.isSuccess) onboardingRepository.setOnboardingFinished() else saved }
                .onSuccess {
                    analytics.track(
                        AnalyticsEvent.OnboardingFinished(
                            language,
                            preselectedLanguage = settingsRepository.phoneLanguage,
                            timeSpent,
                            clicks.toList(),
                        ),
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
