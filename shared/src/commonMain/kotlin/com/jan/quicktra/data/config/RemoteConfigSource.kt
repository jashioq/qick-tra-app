package com.jan.quicktra.data.config

import com.jan.quicktra.domain.model.AppConfig

fun interface RemoteConfigSource {
    /** The defaults if there is none. Throws if it can't be loaded or read. */
    suspend fun load(): AppConfig
}
