package com.jan.quicktra.presentation.onboarding

import com.jan.quicktra.domain.model.Language

data class OnboardingState(
    /** What to translate into. The language of the phone until another one is chosen. */
    val language: Language,
    val isLanguageSheetOpen: Boolean = false,
    val isSaving: Boolean = false,
    val error: OnboardingError? = null,
)

/** A type rather than a message: display strings are resolved in the content composable. */
enum class OnboardingError {
    SaveFailed,
}
