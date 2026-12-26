package com.jan.quicktra.presentation.onboarding

import com.jan.quicktra.domain.model.Language

sealed interface OnboardingAction {
    data object ChangeLanguageClicked : OnboardingAction
    data object LanguageSheetDismissed : OnboardingAction
    data class LanguageClicked(val language: Language) : OnboardingAction
    data object FinishClicked : OnboardingAction
}
