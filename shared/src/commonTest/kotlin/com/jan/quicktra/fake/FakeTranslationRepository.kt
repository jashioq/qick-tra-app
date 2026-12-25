package com.jan.quicktra.fake

import com.jan.quicktra.domain.model.TranslatedWord
import com.jan.quicktra.domain.model.Translation
import com.jan.quicktra.domain.model.isSameWordAs
import com.jan.quicktra.domain.model.uniqueWords
import com.jan.quicktra.domain.repository.TranslationRepository
import kotlin.time.Duration
import kotlin.time.Instant
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map

class FakeTranslationRepository : TranslationRepository {

    override val translations = MutableStateFlow(emptyList<Translation>())

    override fun translation(id: Long): Flow<Translation?> =
        translations.map { all -> all.find { it.id == id } }

    override val words: Flow<List<TranslatedWord>> = translations.map { it.uniqueWords() }

    override fun word(word: String): Flow<TranslatedWord?> =
        words.map { all -> all.find { it.isSameWordAs(word) } }

    /** Set to make [translate] and [delete] fail. */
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

    override suspend fun delete(id: Long): Result<Unit> {
        failure?.let { return Result.failure(it) }
        translations.value = translations.value.filterNot { it.id == id }
        return Result.success(Unit)
    }

    companion object {
        const val DURATION_MILLIS = 1_000L
    }
}
