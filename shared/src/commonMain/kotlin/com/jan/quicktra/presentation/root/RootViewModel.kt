package com.jan.quicktra.presentation.root

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.jan.quicktra.domain.repository.OnboardingRepository
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn

/** Has no user actions, so it does not extend BaseViewModel. */
class RootViewModel(
    repository: OnboardingRepository,
) : ViewModel() {

    val state: StateFlow<RootState> = repository.isOnboardingFinished
        .map { isFinished -> if (isFinished) RootState.Main else RootState.Onboarding }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), RootState.Loading)
}
