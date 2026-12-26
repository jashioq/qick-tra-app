package com.jan.quicktra.presentation.main.settings

import com.jan.quicktra.domain.model.Language

data class SettingsState(
    /** Null, like [translationLanguage], while it is being read. */
    val appLanguage: Language? = null,
    val translationLanguage: Language? = null,
    val isSheetOpen: Boolean = false,
    /** What the sheet shows. Stays as it is while the sheet closes. */
    val sheet: SettingsSheet? = null,
    val error: SettingsError? = null,
    /** Only in debug builds. */
    val canResetOnboarding: Boolean = false,
) {
    fun language(setting: LanguageSetting): Language? = when (setting) {
        LanguageSetting.App -> appLanguage
        LanguageSetting.Translation -> translationLanguage
    }
}

enum class LanguageSetting {
    App,
    Translation,
}

sealed interface SettingsSheet {
    val setting: LanguageSetting

    /** Explains what the setting is for. */
    data class Info(override val setting: LanguageSetting) : SettingsSheet

    /** Has all languages to choose from. */
    data class Picker(override val setting: LanguageSetting) : SettingsSheet
}

enum class SettingsError {
    SaveFailed,
}
