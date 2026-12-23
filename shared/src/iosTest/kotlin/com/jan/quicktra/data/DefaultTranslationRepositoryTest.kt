package com.jan.quicktra.data

import androidx.room3.Room
import app.cash.turbine.test
import com.jan.quicktra.data.database.AppDatabase
import com.jan.quicktra.data.database.createDatabase
import com.jan.quicktra.data.network.TranslationRemoteDataSource
import com.jan.quicktra.data.network.createHttpClient
import com.jan.quicktra.data.repository.DefaultTranslationRepository
import com.jan.quicktra.domain.model.TranslatedWord
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.respond
import io.ktor.client.engine.mock.toByteArray
import io.ktor.client.plugins.ClientRequestException
import io.ktor.http.ContentType
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpMethod
import io.ktor.http.HttpStatusCode
import io.ktor.http.headersOf
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.Json
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs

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
    private val database = createDatabase(Room.inMemoryDatabaseBuilder<AppDatabase>())
    private val repository = DefaultTranslationRepository(
        remoteDataSource = TranslationRemoteDataSource(createHttpClient(engine)),
        translationDao = database.translationDao(),
    )

    @AfterTest
    fun closeDatabase() = database.close()

    @Test
    fun sendsTextAndTargetLanguageAsJson() = runTest {
        repository.translate("shibuya des", "en").getOrThrow()

        val request = engine.requestHistory.single()
        assertEquals(HttpMethod.Post, request.method)
        assertEquals(ContentType.Application.Json, request.body.contentType)
        assertEquals(
            Json.parseToJsonElement("""{"text":"shibuya des","targetLanguage":"en"}"""),
            Json.parseToJsonElement(request.body.toByteArray().decodeToString()),
        )
    }

    @Test
    fun returnsTheTranslationAndSavesIt() = runTest {
        val translation = repository.translate("shibuya des", "en").getOrThrow()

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

            val first = repository.translate("one", "en").getOrThrow()
            assertEquals(listOf(first), awaitItem())

            val second = repository.translate("two", "en").getOrThrow()
            assertEquals(listOf(second, first), awaitItem())
        }
    }

    @Test
    fun serverErrorFailsAndSavesNothing() = runTest {
        status = HttpStatusCode.BadRequest
        responseBody = """{"error":"text is required"}"""

        val result = repository.translate("", "en")

        assertIs<ClientRequestException>(result.exceptionOrNull())
        assertEquals(emptyList(), repository.translations.first())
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
