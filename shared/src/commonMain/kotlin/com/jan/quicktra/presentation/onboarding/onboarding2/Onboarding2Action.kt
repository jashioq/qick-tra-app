package com.jan.quicktra.presentation.onboarding.onboarding2

import com.jan.quicktra.domain.model.Language

sealed interface Onboarding2Action {
    data class LanguageClicked(val language: Language) : Onboarding2Action
    data object FinishClicked : Onboarding2Action
}
