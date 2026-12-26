package com.jan.quicktra.data.repository

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.stringPreferencesKey
import com.jan.quicktra.data.config.RemoteConfigSource
import com.jan.quicktra.data.datastore.observe
import com.jan.quicktra.data.datastore.write
import com.jan.quicktra.domain.model.AppConfig
import com.jan.quicktra.domain.repository.ConfigRepository
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.Json

/** The stored config is the source of truth: loading only ever replaces it. */
class DefaultConfigRepository(
    private val dataStore: DataStore<Preferences>,
    private val remoteSource: RemoteConfigSource,
) : ConfigRepository {

    override val config: Flow<AppConfig> = dataStore.observe { it[CONFIG]?.let(::decode) ?: AppConfig() }

    override suspend fun refresh(): Result<Unit> {
        val loaded = try {
            remoteSource.load()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            return Result.failure(e)
        }
        return dataStore.write { it[CONFIG] = json.encodeToString(loaded) }
    }

    // Another version of the app may have stored something that this one can't read.
    private fun decode(stored: String): AppConfig? =
        try {
            json.decodeFromString(stored)
        } catch (_: SerializationException) {
            null
        }

    private companion object {
        val CONFIG = stringPreferencesKey("app_config")
        val json = Json { ignoreUnknownKeys = true }
    }
}
