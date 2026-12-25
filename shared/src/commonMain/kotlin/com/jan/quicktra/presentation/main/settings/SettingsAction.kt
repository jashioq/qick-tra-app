package com.jan.quicktra.presentation.main.settings

sealed interface SettingsAction {
    data object ShowSheetClicked : SettingsAction
    data object SheetDismissed : SettingsAction
}
