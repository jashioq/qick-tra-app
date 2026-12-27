package com.jan.quicktra.presentation.main.settings

import com.jan.quicktra.domain.model.Language

sealed interface SettingsAction {
    data class InfoClicked(val setting: LanguageSetting) : SettingsAction
    data class SettingClicked(val setting: LanguageSetting) : SettingsAction
    data class LanguageClicked(val setting: LanguageSetting, val language: Language) : SettingsAction
    data object SheetDismissed : SettingsAction
    data object LegalClicked : SettingsAction

    /** Only in debug builds. */
    data object ResetOnboardingClicked : SettingsAction
}
