package com.jan.quicktra.data.datastore

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.MutablePreferences
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.retryWhen

private const val READ_RETRY_DELAY_MILLIS = 1_000L

/**
 * What [read] makes of the preferences, again whenever that changes. While they can't be read, it is
 * made of empty ones.
 */
internal fun <T> DataStore<Preferences>.observe(read: (Preferences) -> T): Flow<T> =
    data
        // Report the default and keep retrying. `catch` would end the flow, so later writes
        // would never be observed.
        .retryWhen { cause, _ ->
            if (!cause.isReadError()) return@retryWhen false
            emit(emptyPreferences())
            delay(READ_RETRY_DELAY_MILLIS)
            true
        }
        .map { read(it) }
        // Every write emits, whatever it changes.
        .distinctUntilChanged()

internal suspend fun DataStore<Preferences>.write(change: (MutablePreferences) -> Unit): Result<Unit> =
    try {
        edit { change(it) }
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Result.failure(e)
    }

// On iOS these are unrelated classes, and the file system throws the okio one.
private fun Throwable.isReadError(): Boolean =
    this is androidx.datastore.core.IOException || this is okio.IOException
