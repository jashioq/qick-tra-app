package com.jan.quicktra.domain.repository

import kotlinx.coroutines.flow.Flow

interface OnboardingRepository {
    val isOnboardingFinished: Flow<Boolean>
    suspend fun setOnboardingFinished(): Result<Unit>

    /** Lets the onboarding be shown again, as if it had never been finished. */
    suspend fun resetOnboarding(): Result<Unit>
}
