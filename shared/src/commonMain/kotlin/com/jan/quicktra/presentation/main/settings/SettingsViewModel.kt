package com.jan.quicktra.presentation.main.settings

import androidx.lifecycle.viewModelScope
import com.jan.quicktra.domain.model.Language
import com.jan.quicktra.domain.repository.OnboardingRepository
import com.jan.quicktra.domain.repository.SettingsRepository
import com.jan.quicktra.presentation.base.BaseViewModel
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

class SettingsViewModel(
    private val repository: SettingsRepository,
    private val onboardingRepository: OnboardingRepository,
    isDebugBuild: Boolean,
) : BaseViewModel<SettingsState, SettingsAction>(SettingsState(canResetOnboarding = isDebugBuild)) {

    init {
        viewModelScope.launch {
            repository.appLanguage.collect { language ->
                _state.update { it.copy(appLanguage = language) }
            }
        }
        viewModelScope.launch {
            repository.translationLanguage.collect { language ->
                _state.update { it.copy(translationLanguage = language) }
            }
        }
    }

    override fun onAction(action: SettingsAction) {
        when (action) {
            is SettingsAction.InfoClicked -> open(SettingsSheet.Info(action.setting))
            is SettingsAction.SettingClicked -> open(SettingsSheet.Picker(action.setting))
            is SettingsAction.LanguageClicked -> choose(action.setting, action.language)
            SettingsAction.SheetDismissed -> _state.update { it.copy(isSheetOpen = false) }
            SettingsAction.ResetOnboardingClicked -> resetOnboarding()
        }
    }

    private fun resetOnboarding() {
        if (!_state.value.canResetOnboarding) return
        // No navigation: the root swaps because the stored flag changed. If it can't be stored, nothing
        // happens, which is good enough for a debug build.
        viewModelScope.launch { onboardingRepository.resetOnboarding() }
    }

    private fun open(sheet: SettingsSheet) =
        _state.update { it.copy(isSheetOpen = true, sheet = sheet, error = null) }

    private fun choose(setting: LanguageSetting, language: Language) {
        _state.update { it.copy(error = null) }
        viewModelScope.launch {
            val result = when (setting) {
                LanguageSetting.App -> repository.setAppLanguage(language)
                LanguageSetting.Translation -> repository.setTranslationLanguage(language)
            }
            result
                .onSuccess { _state.update { it.copy(isSheetOpen = false) } }
                .onFailure { _state.update { it.copy(error = SettingsError.SaveFailed) } }
        }
    }
}
