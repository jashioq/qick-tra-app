package com.jan.quicktra.fake

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.emptyPreferences
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow

class FakeDataStore : DataStore<Preferences> {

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
