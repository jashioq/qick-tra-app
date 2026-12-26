package com.jan.quicktra.presentation.onboarding

import com.jan.quicktra.domain.model.Language

data class OnboardingState(
    /** What to translate into. Null until the language of the phone has been read. */
    val language: Language? = null,
    val isSaving: Boolean = false,
    val error: OnboardingError? = null,
) {
    val canFinish: Boolean get() = language != null && !isSaving
}

/** A type rather than a message: display strings are resolved in the content composable. */
enum class OnboardingError {
    SaveFailed,
}
