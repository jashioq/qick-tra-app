package com.jan.quicktra.data.repository

import com.jan.quicktra.data.database.TranslationDao
import com.jan.quicktra.data.database.TranslationEntity
import com.jan.quicktra.data.database.WordEntity
import com.jan.quicktra.data.network.TranslationRemoteDataSource
import com.jan.quicktra.data.network.TranslationRequest
import com.jan.quicktra.data.network.TranslationResponse
import com.jan.quicktra.domain.model.TranslatedWord
import com.jan.quicktra.domain.model.Translation
import com.jan.quicktra.domain.model.isSameWordAs
import com.jan.quicktra.domain.model.uniqueWords
import com.jan.quicktra.domain.repository.SettingsRepository
import com.jan.quicktra.domain.repository.TranslationRepository
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlin.time.Clock
import kotlin.time.Duration
import kotlin.time.Instant

/** The database is the source of truth: the network only ever adds to it. */
class DefaultTranslationRepository(
    private val remoteDataSource: TranslationRemoteDataSource,
    private val translationDao: TranslationDao,
    private val settingsRepository: SettingsRepository,
) : TranslationRepository {

    override val translations: Flow<List<Translation>> =
        translationDao.observeAll().map { entities -> entities.map { it.toTranslation() } }

    override fun translation(id: Long): Flow<Translation?> =
        translationDao.observe(id).map { it?.toTranslation() }

    override val words: Flow<List<TranslatedWord>> =
        translations.map { it.uniqueWords() }.distinctUntilChanged()

    override fun word(word: String): Flow<TranslatedWord?> =
        words.map { all -> all.find { it.isSameWordAs(word) } }.distinctUntilChanged()

    override suspend fun translate(
        text: String,
        delayRange: ClosedRange<Duration>,
    ): Result<Translation> =
        try {
            val request = TranslationRequest(text, settingsRepository.translationLanguage.first().code)
            val response = delayWithin(delayRange) { remoteDataSource.translate(request) }
            val entity = response.toEntity(request)
            val id = translationDao.insert(entity)
            Result.success(entity.copy(id = id).toTranslation())
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }

    override suspend fun delete(id: Long): Result<Unit> =
        try {
            translationDao.delete(id)
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
}

private fun TranslationResponse.toEntity(request: TranslationRequest) = TranslationEntity(
    sourceText = request.text,
    targetLanguage = request.targetLanguage,
    phrase = phrase,
    translation = translation,
    words = words.map { WordEntity(it.word, it.reading, it.meaning, it.explanation) },
    explanation = explanation,
    createdAtMillis = Clock.System.now().toEpochMilliseconds(),
)

private fun TranslationEntity.toTranslation() = Translation(
    id = id,
    sourceText = sourceText,
    targetLanguage = targetLanguage,
    phrase = phrase,
    translation = translation,
    words = words.map { TranslatedWord(it.word, it.reading, it.meaning, it.explanation) },
    explanation = explanation,
    createdAt = Instant.fromEpochMilliseconds(createdAtMillis),
)
