package com.jan.quicktra.data

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import app.cash.turbine.test
import com.jan.quicktra.data.repository.DataStoreOnboardingRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs

class DataStoreOnboardingRepositoryTest {

    private val dataStore = FakeDataStore()
    private val repository = DataStoreOnboardingRepository(dataStore)

    @Test
    fun finishedFlagIsFalseUntilSet() = runTest {
        repository.isOnboardingFinished.test {
            assertEquals(false, awaitItem())

            repository.setOnboardingFinished()
            assertEquals(true, awaitItem())
        }
    }

    @Test
    fun unrelatedWritesDoNotEmitAgain() = runTest {
        repository.isOnboardingFinished.test {
            assertEquals(false, awaitItem())

            dataStore.edit { it[booleanPreferencesKey("unrelated")] = true }
            expectNoEvents()
        }
    }

    @Test
    fun okioReadErrorReportsFalseThenRecovers() = runTest {
        assertRecoversFrom(okio.IOException("unreadable"))
    }

    @Test
    fun dataStoreReadErrorReportsFalseThenRecovers() = runTest {
        assertRecoversFrom(androidx.datastore.core.IOException("unreadable", null))
    }

    @Test
    fun otherReadErrorsAreNotSwallowed() = runTest {
        dataStore.readFailure = IllegalStateException("bug")

        repository.isOnboardingFinished.test {
            assertIs<IllegalStateException>(awaitError())
        }
    }

    private suspend fun assertRecoversFrom(failure: Throwable) {
        repository.setOnboardingFinished()
        dataStore.readFailure = failure

        repository.isOnboardingFinished.test {
            assertEquals(false, awaitItem())

            dataStore.readFailure = null
            assertEquals(true, awaitItem())
        }
    }
}

private class FakeDataStore : DataStore<Preferences> {

    private val preferences = MutableStateFlow(emptyPreferences())

    /** Set to make new reads of [data] fail. */
    var readFailure: Throwable? = null

    override val data: Flow<Preferences> = flow {
        readFailure?.let { throw it }
        emitAll(preferences)
    }

    override suspend fun updateData(
        transform: suspend (Preferences) -> Preferences,
    ): Preferences = transform(preferences.value).also { preferences.value = it }
}
