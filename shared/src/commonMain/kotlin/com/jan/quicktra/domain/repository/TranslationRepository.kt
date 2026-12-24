package com.jan.quicktra.domain.repository

import com.jan.quicktra.domain.model.Translation
import kotlin.time.Duration
import kotlinx.coroutines.flow.Flow

interface TranslationRepository {
    /** All saved translations, newest first. */
    val translations: Flow<List<Translation>>

    /** The saved translation with this [id], or null if there is none. */
    fun translation(id: Long): Flow<Translation?>

    /**
     * Translates [text] and saves the outcome. [targetLanguage] is a language code, such as "en".
     *
     * A response that comes before the start of [delayRange] is saved and returned at a random point
     * in the range instead, counted from the call. A later one is not held back, and neither is a
     * failure.
     */
    suspend fun translate(
        text: String,
        targetLanguage: String,
        delayRange: ClosedRange<Duration>,
    ): Result<Translation>

    /** Deletes the saved translation with this [id] for good. Succeeds too if there is none. */
    suspend fun delete(id: Long): Result<Unit>
}
