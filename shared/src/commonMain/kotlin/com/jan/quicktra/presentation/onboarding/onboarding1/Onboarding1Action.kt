package com.jan.quicktra.presentation.onboarding.onboarding1

sealed interface Onboarding1Action {
    data object StartClicked : Onboarding1Action
}
