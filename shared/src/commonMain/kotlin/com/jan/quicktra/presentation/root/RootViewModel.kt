package com.jan.quicktra.presentation.root

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.jan.quicktra.domain.analytics.ScreenTracker
import com.jan.quicktra.domain.model.AppUpdate
import com.jan.quicktra.domain.model.Language
import com.jan.quicktra.domain.model.UpdatePhase
import com.jan.quicktra.domain.repository.ConfigRepository
import com.jan.quicktra.domain.repository.OnboardingRepository
import com.jan.quicktra.domain.repository.SettingsRepository
import kotlin.time.Clock
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Duration.Companion.seconds
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull

/** How often the config is loaded while the app is open. */
private val CONFIG_INTERVAL = 5.minutes

/** While waiting for a time, the clock is looked at this often, because somebody may set it. */
private val CLOCK_INTERVAL = 10.seconds

/** An update can only be offered while the app starts, which is until the config is loaded, but no longer than this. */
private val START_LIMIT = 5.seconds

/** Has a single user action, so it does not extend BaseViewModel. */
class RootViewModel(
    repository: OnboardingRepository,
    settingsRepository: SettingsRepository,
    private val configRepository: ConfigRepository,
    private val screenTracker: ScreenTracker,
    private val appVersion: String,
    private val clock: Clock = Clock.System,
) : ViewModel() {

    /** Null while there is nothing to show. */
    @OptIn(ExperimentalCoroutinesApi::class)
    private val update: Flow<RootState.Update?> =
        combine(configRepository.config, settingsRepository.appLanguage) { config, language -> config.update to language }
            .distinctUntilChanged()
            .flatMapLatest { (update, language) ->
                if (update == null) flowOf(null) else phases(update).map { it.toState(update, language) }
            }

    /** Whether an update that is not forced may be shown: once per start, and never in the middle of something. */
    private val canOfferUpdate = MutableStateFlow(true)

    val state: StateFlow<RootState> =
        combine(repository.isOnboardingFinished, update, canOfferUpdate) { isFinished, update, canOffer ->
            when {
                update != null && (update.isForced || canOffer) -> update
                isFinished -> RootState.Main
                else -> RootState.Onboarding
            }
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), RootState.Loading)

    /** Null while it is being read. */
    val appLanguage: StateFlow<Language?> = settingsRepository.appLanguage
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    private var refreshing: Job? = null
    private val firstRefresh = Job()

    init {
        viewModelScope.launch {
            withTimeoutOrNull(START_LIMIT) { firstRefresh.join() }
            val update = configRepository.config.first().update
            if (update?.phase(appVersion, clock.now()) != UpdatePhase.Optional) canOfferUpdate.value = false
        }
    }

    /**
     * Also at the start of the app, which doesn't wait for the config: it goes by the last one until the new
     * one is there. If that can't be loaded, the next time is soon enough.
     */
    fun onForeground() {
        screenTracker.onForeground()
        refreshing?.cancel()
        refreshing = viewModelScope.launch {
            while (true) {
                configRepository.refresh()
                firstRefresh.complete()
                delay(CONFIG_INTERVAL)
            }
        }
    }

    fun onBackground() {
        screenTracker.onBackground()
        refreshing?.cancel()
    }

    /** Until the app starts the next time, or the update is forced. */
    fun onUpdatePutOff() {
        canOfferUpdate.value = false
    }

    /** Each one comes at that very moment. */
    private fun phases(update: AppUpdate): Flow<UpdatePhase> = flow {
        while (true) {
            val now = clock.now()
            emit(update.phase(appVersion, now))
            val next = update.nextChange(now) ?: break
            delay(minOf(next - now, CLOCK_INTERVAL))
        }
    }.distinctUntilChanged()
}

private fun UpdatePhase.toState(update: AppUpdate, language: Language): RootState.Update? {
    if (this == UpdatePhase.None) return null
    return RootState.Update(
        isForced = this == UpdatePhase.Forced,
        header = update.header[language.code]?.ifBlank { null },
        details = update.details[language.code]?.ifBlank { null },
    )
}
