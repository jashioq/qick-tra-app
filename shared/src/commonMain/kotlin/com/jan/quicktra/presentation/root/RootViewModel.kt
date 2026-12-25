package com.jan.quicktra.presentation.root

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.jan.quicktra.domain.model.Language
import com.jan.quicktra.domain.repository.OnboardingRepository
import com.jan.quicktra.domain.repository.SettingsRepository
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn

/** Has no user actions, so it does not extend BaseViewModel. */
class RootViewModel(
    repository: OnboardingRepository,
    settingsRepository: SettingsRepository,
) : ViewModel() {

    val state: StateFlow<RootState> = repository.isOnboardingFinished
        .map { isFinished -> if (isFinished) RootState.Main else RootState.Onboarding }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), RootState.Loading)

    /** Null while it is being read. */
    val appLanguage: StateFlow<Language?> = settingsRepository.appLanguage
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)
}
