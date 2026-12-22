package com.jan.quicktra.presentation.main.screen1

import com.jan.quicktra.presentation.base.BaseViewModel
import kotlinx.coroutines.flow.update

class Screen1ViewModel : BaseViewModel<Screen1State, Screen1Action>(Screen1State()) {

    override fun onAction(action: Screen1Action) {
        when (action) {
            is Screen1Action.TextChanged ->
                _state.update { it.copy(text = action.value) }

            // Plain navigation, handled by Screen1Screen.
            Screen1Action.OpenScreen2Clicked -> Unit

            is Screen1Action.ResultReceived ->
                _state.update { it.copy(text = action.value) }
        }
    }
}
