package com.jan.quicktra.fake

import com.jan.quicktra.domain.repository.OnboardingRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow

class FakeOnboardingRepository(isFinished: Boolean = false) : OnboardingRepository {

    private val finished = MutableStateFlow(isFinished)

    /** Set to make [setOnboardingFinished] fail. */
    var failure: Throwable? = null

    var saveCount = 0
        private set

    override val isOnboardingFinished: Flow<Boolean> = finished

    override suspend fun setOnboardingFinished(): Result<Unit> {
        saveCount++
        failure?.let { return Result.failure(it) }
        finished.value = true
        return Result.success(Unit)
    }

    override suspend fun resetOnboarding(): Result<Unit> {
        failure?.let { return Result.failure(it) }
        finished.value = false
        return Result.success(Unit)
    }
}
