package com.jan.quicktra.domain.repository

import kotlinx.coroutines.flow.Flow

interface OnboardingRepository {
    val isOnboardingFinished: Flow<Boolean>
    suspend fun setOnboardingFinished(): Result<Unit>
}
