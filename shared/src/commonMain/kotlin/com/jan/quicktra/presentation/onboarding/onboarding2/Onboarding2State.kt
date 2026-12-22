package com.jan.quicktra.presentation.onboarding.onboarding2

data class Onboarding2State(
    val isSaving: Boolean = false,
    val error: Onboarding2Error? = null,
)

/** A type rather than a message: display strings are resolved in the content composable. */
enum class Onboarding2Error {
    SaveFailed,
}
