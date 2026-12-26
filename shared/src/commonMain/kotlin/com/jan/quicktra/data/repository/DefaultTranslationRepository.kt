package com.jan.quicktra.data.repository

import com.jan.quicktra.data.analytics.errorType
import com.jan.quicktra.data.analytics.serviceStatus
import com.jan.quicktra.data.database.TranslationDao
import com.jan.quicktra.data.database.TranslationEntity
import com.jan.quicktra.data.database.WordEntity
import com.jan.quicktra.data.network.TranslationRemoteDataSource
import com.jan.quicktra.data.network.TranslationRequest
import com.jan.quicktra.data.network.TranslationResponse
import com.jan.quicktra.domain.analytics.Analytics
import com.jan.quicktra.domain.analytics.AnalyticsEvent
import com.jan.quicktra.domain.analytics.FailedAction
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
import kotlin.time.TimeSource
import kotlin.time.measureTimedValue
import kotlin.uuid.Uuid

/** The database is the source of truth: the network only ever adds to it. */
class DefaultTranslationRepository(
    private val remoteDataSource: TranslationRemoteDataSource,
    private val translationDao: TranslationDao,
    private val settingsRepository: SettingsRepository,
    private val analytics: Analytics,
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
    ): Result<Translation> {
        val start = TimeSource.Monotonic.markNow()
        val requestId = Uuid.random().toString()
        return try {
            val request = TranslationRequest(text, settingsRepository.translationLanguage.first().code)
            analytics.track(AnalyticsEvent.TranslationRequested(requestId, request.text, request.targetLanguage))
            // Measured inside, so without the time that a fast response is held back.
            val (response, apiTime) = delayWithin(delayRange) {
                measureTimedValue { remoteDataSource.translate(request) }
            }
            val entity = response.toEntity(request)
            val id = translationDao.insert(entity)
            val translation = entity.copy(id = id).toTranslation()
            analytics.track(
                AnalyticsEvent.TranslationResult(requestId, translation, apiTime, totalTime = start.elapsedNow()),
            )
            Result.success(translation)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            trackError(
                FailedAction.Translate,
                e,
                mapOf(
                    "request_id" to requestId,
                    "requested_phrase" to text,
                    "total_time_ms" to start.elapsedNow().inWholeMilliseconds,
                ),
            )
            Result.failure(e)
        }
    }

    override suspend fun delete(id: Long): Result<Unit> =
        try {
            // Read first: afterwards nobody knows what it was.
            val deleted = translationDao.observe(id).first()?.toTranslation()
            translationDao.delete(id)
            if (deleted != null) analytics.track(AnalyticsEvent.TranslationDeleted(deleted))
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            trackError(FailedAction.DeleteTranslation, e, mapOf("translation_id" to id))
            Result.failure(e)
        }

    private fun trackError(action: FailedAction, cause: Exception, details: Map<String, Any?>) =
        analytics.track(
            AnalyticsEvent.Error(
                action = action,
                type = cause.errorType(),
                cause = cause,
                details = details + ("service_status" to cause.serviceStatus),
            ),
        )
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
