package com.jan.quicktra.presentation.main.settings

import com.jan.quicktra.presentation.base.BaseViewModel
import kotlinx.coroutines.flow.update

class SettingsViewModel : BaseViewModel<SettingsState, SettingsAction>(SettingsState()) {

    override fun onAction(action: SettingsAction) {
        when (action) {
            SettingsAction.ShowSheetClicked -> _state.update { it.copy(isSheetOpen = true) }
            SettingsAction.SheetDismissed -> _state.update { it.copy(isSheetOpen = false) }
        }
    }
}
