package com.jan.quicktra.data

import androidx.room3.Room
import app.cash.turbine.test
import com.jan.quicktra.PHRASE_API_KEY
import com.jan.quicktra.data.database.AppDatabase
import com.jan.quicktra.data.database.createDatabase
import com.jan.quicktra.data.network.TranslationRemoteDataSource
import com.jan.quicktra.data.network.createHttpClient
import com.jan.quicktra.data.repository.DefaultTranslationRepository
import com.jan.quicktra.domain.analytics.AnalyticsEvent
import com.jan.quicktra.domain.analytics.ErrorType
import com.jan.quicktra.domain.model.Language
import com.jan.quicktra.domain.model.TranslatedWord
import com.jan.quicktra.fake.FakeAnalytics
import com.jan.quicktra.fake.FakeSettingsRepository
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.respond
import io.ktor.client.engine.mock.toByteArray
import io.ktor.client.plugins.ClientRequestException
import io.ktor.http.ContentType
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpMethod
import io.ktor.http.HttpStatusCode
import io.ktor.http.headersOf
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.time.Duration
import kotlin.time.Duration.Companion.hours
import kotlin.time.Duration.Companion.minutes
import kotlinx.coroutines.async
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.currentTime
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.Json

/** Runs against a real in-memory database. Only the server is fake. */
class DefaultTranslationRepositoryTest {

    private var status = HttpStatusCode.OK
    private var responseBody = RESPONSE

    private val engine = MockEngine {
        respond(
            content = responseBody,
            status = status,
            headers = headersOf(HttpHeaders.ContentType, ContentType.Application.Json.toString()),
        )
    }
    private val noDelay = Duration.ZERO..Duration.ZERO
    private val database = createDatabase(Room.inMemoryDatabaseBuilder<AppDatabase>())
    private val settings = FakeSettingsRepository()
    private val analytics = FakeAnalytics()
    private val repository = DefaultTranslationRepository(
        remoteDataSource = TranslationRemoteDataSource(createHttpClient(engine)),
        translationDao = database.translationDao(),
        settingsRepository = settings,
        analytics = analytics,
    )

    @AfterTest
    fun closeDatabase() = database.close()

    @Test
    fun sendsTextAndTargetLanguageAsJson() = runTest {
        repository.translate("shibuya des", noDelay).getOrThrow()

        val request = engine.requestHistory.single()
        assertEquals(HttpMethod.Post, request.method)
        assertEquals(ContentType.Application.Json, request.body.contentType)
        assertEquals(
            Json.parseToJsonElement("""{"text":"shibuya des","targetLanguage":"en"}"""),
            Json.parseToJsonElement(request.body.toByteArray().decodeToString()),
        )
    }

    @Test
    fun sendsTheApiKey() = runTest {
        repository.translate("shibuya des", noDelay).getOrThrow()

        assertEquals(PHRASE_API_KEY, engine.requestHistory.single().headers["x-api-key"])
    }

    @Test
    fun translatesIntoTheChosenLanguage() = runTest {
        settings.setTranslationLanguage(Language.Polish)

        val translation = repository.translate("shibuya des", noDelay).getOrThrow()

        val body = engine.requestHistory.single().body.toByteArray().decodeToString()
        assertEquals(
            Json.parseToJsonElement("""{"text":"shibuya des","targetLanguage":"pl"}"""),
            Json.parseToJsonElement(body),
        )
        assertEquals("pl", translation.targetLanguage)
    }

    @Test
    fun returnsTheTranslationAndSavesIt() = runTest {
        val translation = repository.translate("shibuya des", noDelay).getOrThrow()

        assertEquals("shibuya des", translation.sourceText)
        assertEquals("en", translation.targetLanguage)
        assertEquals("渋谷です", translation.phrase)
        assertEquals("It is Shibuya", translation.translation)
        assertEquals("Said on trains.", translation.explanation)
        assertEquals(
            listOf(
                TranslatedWord("渋谷", "Shibuya", "Shibuya", "A station."),
                TranslatedWord("です", "desu", "is", "Polite ending."),
            ),
            translation.words,
        )
        assertEquals(listOf(translation), repository.translations.first())
    }

    @Test
    fun observersSeeNewTranslationsNewestFirst() = runTest {
        repository.translations.test {
            assertEquals(emptyList(), awaitItem())

            val first = repository.translate("one", noDelay).getOrThrow()
            assertEquals(listOf(first), awaitItem())

            val second = repository.translate("two", noDelay).getOrThrow()
            assertEquals(listOf(second, first), awaitItem())
        }
    }

    @Test
    fun findsATranslationByItsId() = runTest {
        val first = repository.translate("one", noDelay).getOrThrow()
        repository.translate("two", noDelay).getOrThrow()

        assertEquals(first, repository.translation(first.id).first())
        assertNull(repository.translation(id = 99).first())
    }

    @Test
    fun deletesOnlyTheTranslationWithTheId() = runTest {
        val first = repository.translate("one", noDelay).getOrThrow()
        val second = repository.translate("two", noDelay).getOrThrow()

        repository.delete(first.id).getOrThrow()

        assertEquals(listOf(second), repository.translations.first())
        assertTrue(repository.delete(id = 99).isSuccess)
    }

    @Test
    fun wordsAreUniqueAndTheNewestOneCounts() = runTest {
        repository.translate("one", noDelay).getOrThrow()
        responseBody = """
            {
              "phrase": "Desu です",
              "translation": "",
              "words": [
                {"word":"Desu","reading":"","meaning":"is","explanation":""},
                {"word":"desu","reading":"","meaning":"again","explanation":""},
                {"word":" ","reading":"","meaning":"nothing","explanation":""},
                {"word":"です","reading":"desu","meaning":"to be","explanation":"New."}
              ],
              "explanation": ""
            }
        """.trimIndent()
        val second = repository.translate("two", noDelay).getOrThrow()

        assertEquals(
            listOf("Desu" to "is", "です" to "to be", "渋谷" to "Shibuya"),
            repository.words.first().map { it.word to it.meaning },
        )
        assertEquals("New.", repository.word("です").first()?.explanation)
        assertNull(repository.word("駅").first())

        // The older one is still there.
        repository.delete(second.id).getOrThrow()
        assertEquals("Polite ending.", repository.word("です").first()?.explanation)
    }

    @Test
    fun aFastResponseIsSavedAndReturnedOnlyAfterTheDelay() = runTest {
        // The hour is virtual, the short time the mock server needs is not.
        val almostAnHour = 59.minutes.inWholeMilliseconds
        val savedAt = async {
            repository.translations.first { it.isNotEmpty() }
            currentTime
        }

        repository.translate("shibuya des", 1.hours..1.hours).getOrThrow()

        assertTrue(currentTime >= almostAnHour, "returned at $currentTime ms")
        assertTrue(savedAt.await() >= almostAnHour, "saved at ${savedAt.await()} ms")
    }

    @Test
    fun serverErrorFailsAndSavesNothing() = runTest {
        status = HttpStatusCode.BadRequest
        responseBody = """{"error":"text is required"}"""

        val result = repository.translate("", noDelay)

        assertIs<ClientRequestException>(result.exceptionOrNull())
        assertEquals(emptyList(), repository.translations.first())
    }

    @Test
    fun reportsTheRequestAndTheResultOfATranslation() = runTest {
        val translation = repository.translate("shibuya des", noDelay).getOrThrow()

        val (request, result) = analytics.events
        assertIs<AnalyticsEvent.TranslationRequested>(request)
        assertIs<AnalyticsEvent.TranslationResult>(result)
        assertEquals("en", request.targetLanguage)
        assertEquals(request.requestId, result.requestId)
        assertEquals(translation, result.translation)
        assertTrue(result.apiTime <= result.totalTime)

        val properties = result.properties
        assertEquals(translation.id, properties["translation_id"])
        assertEquals("en", properties["target_language"])
    }

    /** The privacy policy says so. */
    @Test
    fun noEventHasWhatWasTypedOrTranslated() = runTest {
        val translation = repository.translate("shibuya des", noDelay).getOrThrow()
        analytics.track(AnalyticsEvent.PhraseClicked(translation))
        analytics.track(AnalyticsEvent.WordClicked(translation))
        repository.delete(translation.id).getOrThrow()
        // Both errors quote the answer in their message.
        status = HttpStatusCode.InternalServerError
        repository.translate("shibuya des", noDelay)
        status = HttpStatusCode.OK
        responseBody = """{"phrase":"渋谷です","translation":"It is Shibuya"}"""
        repository.translate("shibuya des", noDelay)

        assertEquals(9, analytics.events.size)
        analytics.events.forEach { event ->
            val sent = event.properties.toString()
            listOf("shibuya", "渋谷", "trains").forEach {
                assertFalse(sent.contains(it, ignoreCase = true), "${event.name} has $it: $sent")
            }
        }
    }

    @Test
    fun reportsWhyATranslationFailed() = runTest {
        status = HttpStatusCode.InternalServerError
        repository.translate("one", noDelay)
        status = HttpStatusCode.OK
        responseBody = """{"unexpected":true}"""
        repository.translate("two", noDelay)

        val errors = analytics.events.filterIsInstance<AnalyticsEvent.Error>()
        assertEquals(listOf(ErrorType.Service, ErrorType.BadResponse), errors.map { it.type })
        assertEquals(500, errors[0].properties["service_status"])
        val requests = analytics.events.filterIsInstance<AnalyticsEvent.TranslationRequested>()
        assertEquals(requests.map { it.requestId }, errors.map { it.properties["request_id"] })
    }

    @Test
    fun reportsWhatWasDeleted() = runTest {
        val translation = repository.translate("one", noDelay).getOrThrow()
        analytics.events.clear()

        repository.delete(translation.id).getOrThrow()
        // There is nothing to report the second time.
        repository.delete(translation.id).getOrThrow()

        assertEquals(listOf<AnalyticsEvent>(AnalyticsEvent.TranslationDeleted(translation)), analytics.events)
    }

    private companion object {
        val RESPONSE = """
            {
              "phrase": "渋谷です",
              "translation": "It is Shibuya",
              "words": [
                {"word":"渋谷","reading":"Shibuya","meaning":"Shibuya","explanation":"A station."},
                {"word":"です","reading":"desu","meaning":"is","explanation":"Polite ending."}
              ],
              "explanation": "Said on trains."
            }
        """.trimIndent()
    }
}
