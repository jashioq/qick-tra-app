package com.jan.quicktra.presentation.onboarding.onboarding2

sealed interface Onboarding2Action {
    data object FinishClicked : Onboarding2Action
}
