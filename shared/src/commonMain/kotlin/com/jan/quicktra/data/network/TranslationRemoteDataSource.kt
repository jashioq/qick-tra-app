package com.jan.quicktra.data.network

import com.jan.quicktra.PHRASE_API_KEY
import io.ktor.client.HttpClient
import io.ktor.client.call.body
import io.ktor.client.request.header
import io.ktor.client.request.post
import io.ktor.client.request.setBody
import io.ktor.http.ContentType
import io.ktor.http.contentType

class TranslationRemoteDataSource(private val httpClient: HttpClient) {

    suspend fun translate(request: TranslationRequest): TranslationResponse =
        httpClient.post(TRANSLATE_URL) {
            contentType(ContentType.Application.Json)
            header("x-api-key", PHRASE_API_KEY)
            setBody(request)
        }.body()

    private companion object {
        const val TRANSLATE_URL =
            "https://yop6ql67gkmkru7a37iakifpuq0zapsh.lambda-url.us-east-1.on.aws/"
    }
}
