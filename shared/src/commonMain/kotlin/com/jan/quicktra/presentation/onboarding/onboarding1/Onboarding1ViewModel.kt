package com.jan.quicktra.presentation.onboarding.onboarding1

import com.jan.quicktra.presentation.base.BaseViewModel

class Onboarding1ViewModel :
    BaseViewModel<Onboarding1State, Onboarding1Action>(Onboarding1State) {

    override fun onAction(action: Onboarding1Action) {
        when (action) {
            // Plain navigation, handled by Onboarding1Screen.
            Onboarding1Action.StartClicked -> Unit
        }
    }
}
