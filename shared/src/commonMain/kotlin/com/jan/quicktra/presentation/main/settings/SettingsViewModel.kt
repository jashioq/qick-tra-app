package com.jan.quicktra.presentation.main.settings

import androidx.lifecycle.viewModelScope
import com.jan.quicktra.domain.model.Language
import com.jan.quicktra.domain.repository.SettingsRepository
import com.jan.quicktra.presentation.base.BaseViewModel
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

class SettingsViewModel(
    private val repository: SettingsRepository,
) : BaseViewModel<SettingsState, SettingsAction>(SettingsState()) {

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
        }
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
