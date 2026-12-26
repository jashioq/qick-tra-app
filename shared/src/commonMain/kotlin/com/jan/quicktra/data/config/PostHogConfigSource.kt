package com.jan.quicktra.data.config

import com.jan.quicktra.domain.model.AppConfig
import com.posthog.kmp.PostHog
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive

private const val CONFIG_FLAG = "app_config"

/** Reads the payload of a flag. While the flag is off, or doesn't exist, the defaults count. */
class PostHogConfigSource : RemoteConfigSource {

    override suspend fun load(): AppConfig {
        reload()
        // Without the event that PostHog would otherwise send for every read.
        val payload = PostHog.getFeatureFlagResult(CONFIG_FLAG, sendFeatureFlagEvent = false)?.payload
        return payload.toAppConfig()
    }

    private suspend fun reload() = suspendCancellableCoroutine { continuation ->
        PostHog.reloadFeatureFlags { loaded ->
            if (!continuation.isActive) return@reloadFeatureFlags
            if (loaded.errorsLoading) {
                continuation.resumeWithException(IllegalStateException("PostHog could not load its flags"))
            } else {
                continuation.resume(Unit)
            }
        }
    }
}

private val json = Json { ignoreUnknownKeys = true }

/** PostHog hands out JSON as maps, lists and simple values, or as the text itself. */
internal fun Any?.toAppConfig(): AppConfig = when (this) {
    null -> AppConfig()
    is String -> json.decodeFromString(this)
    else -> json.decodeFromJsonElement(AppConfig.serializer(), toJsonElement())
}

private fun Any?.toJsonElement(): JsonElement = when (this) {
    null -> JsonNull
    is Boolean -> JsonPrimitive(this)
    // Every number may come as a floating point one, which a whole number can't be read from.
    is Double -> if (this % 1.0 == 0.0) JsonPrimitive(toLong()) else JsonPrimitive(this)
    is Number -> JsonPrimitive(this)
    is Map<*, *> -> JsonObject(entries.associate { (key, value) -> key.toString() to value.toJsonElement() })
    is List<*> -> JsonArray(map { it.toJsonElement() })
    else -> JsonPrimitive(toString())
}
