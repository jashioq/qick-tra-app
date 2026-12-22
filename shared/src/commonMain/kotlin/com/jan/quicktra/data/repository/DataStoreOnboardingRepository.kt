package com.jan.quicktra.data.repository

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import com.jan.quicktra.domain.repository.OnboardingRepository
import androidx.datastore.preferences.core.emptyPreferences
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.retryWhen

class DataStoreOnboardingRepository(
    private val dataStore: DataStore<Preferences>,
) : OnboardingRepository {

    override val isOnboardingFinished: Flow<Boolean> =
        dataStore.data
            // Report the default and keep retrying. `catch` would end the flow, so later writes
            // would never be observed.
            .retryWhen { cause, _ ->
                if (!cause.isReadError()) return@retryWhen false
                emit(emptyPreferences())
                delay(READ_RETRY_DELAY_MILLIS)
                true
            }
            .map { preferences -> preferences[ONBOARDING_FINISHED] ?: false }
            .distinctUntilChanged()

    override suspend fun setOnboardingFinished(): Result<Unit> =
        try {
            dataStore.edit { preferences -> preferences[ONBOARDING_FINISHED] = true }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }

    // On iOS these are unrelated classes, and the file system throws the okio one.
    private fun Throwable.isReadError(): Boolean =
        this is androidx.datastore.core.IOException || this is okio.IOException

    private companion object {
        const val READ_RETRY_DELAY_MILLIS = 1_000L
        val ONBOARDING_FINISHED = booleanPreferencesKey("onboarding_finished")
    }
}
