package com.jan.quicktra.domain.model

import kotlin.time.Instant
import kotlinx.serialization.Serializable

/**
 * What can be changed without a release. It is the JSON payload of the flag `app_config` in PostHog, with the
 * same names. To add something, add a property with a default, which counts wherever the payload doesn't have it.
 */
@Serializable
data class AppConfig(
    /** Null if there is nothing to update to. */
    val update: AppUpdate? = null,
)

/**
 * Asks to update the app, and later makes sure of it. Both times are by the clock of the phone, and in ISO 8601
 * with a time zone, such as 2027-01-10T18:00:00+01:00. If they are the same, there is no asking.
 */
@Serializable
data class AppUpdate(
    /** Exactly these have to be updated, as the App Store shows them, such as 1.0. */
    val versions: List<String>,
    /** From then on, the app asks whenever it starts. */
    val showFrom: Instant,
    /** From then on, nothing else works. */
    val forceFrom: Instant,
    /** What the screen says instead of its own text, by the code of the language, such as en. */
    val header: Map<String, String> = emptyMap(),
    val details: Map<String, String> = emptyMap(),
) {
    fun phase(version: String, now: Instant): UpdatePhase = when {
        version !in versions -> UpdatePhase.None
        now >= forceFrom -> UpdatePhase.Forced
        now >= showFrom -> UpdatePhase.Optional
        else -> UpdatePhase.None
    }

    /** When the next phase starts, or null if this is the last one. */
    fun nextChange(now: Instant): Instant? = listOf(showFrom, forceFrom).filter { it > now }.minOrNull()
}

enum class UpdatePhase { None, Optional, Forced }
