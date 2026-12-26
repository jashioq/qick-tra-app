package com.jan.quicktra.domain.repository

import com.jan.quicktra.domain.model.AppConfig
import kotlinx.coroutines.flow.Flow

interface ConfigRepository {
    /** The last one that was loaded, also after a restart and offline. The defaults if there is none. */
    val config: Flow<AppConfig>

    /** Loads the current one. If that fails, [config] stays as it is. */
    suspend fun refresh(): Result<Unit>
}
