package com.jan.quicktra.fake

import com.jan.quicktra.domain.model.Translation
import com.jan.quicktra.domain.repository.TranslationRepository
import kotlin.time.Duration
import kotlin.time.Instant
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow

class FakeTranslationRepository : TranslationRepository {

    override val translations = MutableStateFlow(emptyList<Translation>())

    /** Set to make [translate] fail. */
    var failure: Throwable? = null

    /** The text and target language of each [translate] call. */
    val requests = mutableListOf<Pair<String, String>>()

    var lastDelayRange: ClosedRange<Duration>? = null
        private set

    /** Always takes [DURATION_MILLIS], whatever the delay range. The phrase is the text in upper case. */
    override suspend fun translate(
        text: String,
        targetLanguage: String,
        delayRange: ClosedRange<Duration>,
    ): Result<Translation> {
        requests += text to targetLanguage
        lastDelayRange = delayRange
        delay(DURATION_MILLIS)
        failure?.let { return Result.failure(it) }
        val translation = Translation(
            id = requests.size.toLong(),
            sourceText = text,
            targetLanguage = targetLanguage,
            phrase = text.uppercase(),
            translation = "",
            words = emptyList(),
            explanation = "",
            createdAt = Instant.fromEpochMilliseconds(0),
        )
        translations.value = listOf(translation) + translations.value
        return Result.success(translation)
    }

    companion object {
        const val DURATION_MILLIS = 1_000L
    }
}
