package com.jan.quicktra.data.repository

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import com.jan.quicktra.data.datastore.observe
import com.jan.quicktra.data.datastore.write
import com.jan.quicktra.domain.repository.OnboardingRepository
import kotlinx.coroutines.flow.Flow

class DataStoreOnboardingRepository(
    private val dataStore: DataStore<Preferences>,
) : OnboardingRepository {

    override val isOnboardingFinished: Flow<Boolean> =
        dataStore.observe { it[ONBOARDING_FINISHED] ?: false }

    override suspend fun setOnboardingFinished(): Result<Unit> =
        dataStore.write { it[ONBOARDING_FINISHED] = true }

    override suspend fun resetOnboarding(): Result<Unit> =
        dataStore.write { it.remove(ONBOARDING_FINISHED) }

    private companion object {
        val ONBOARDING_FINISHED = booleanPreferencesKey("onboarding_finished")
    }
}
