package com.jan.quicktra.data.analytics

import androidx.sqlite.SQLiteException
import com.jan.quicktra.domain.analytics.ErrorType
import io.ktor.client.call.NoTransformationFoundException
import io.ktor.client.network.sockets.ConnectTimeoutException
import io.ktor.client.network.sockets.SocketTimeoutException
import io.ktor.client.plugins.HttpRequestTimeoutException
import io.ktor.client.plugins.ResponseException
import io.ktor.serialization.ContentConvertException
import kotlinx.serialization.SerializationException

/** Of what the service or the database threw. */
internal fun Throwable.errorType(): ErrorType = when (this) {
    is ResponseException -> ErrorType.Service
    is HttpRequestTimeoutException, is ConnectTimeoutException, is SocketTimeoutException -> ErrorType.Timeout
    is ContentConvertException, is NoTransformationFoundException, is SerializationException -> ErrorType.BadResponse
    is SQLiteException -> ErrorType.Storage
    is kotlinx.io.IOException -> ErrorType.Network
    else -> ErrorType.Unknown
}

/** The status of the answer, if the service answered with an error. */
internal val Throwable.serviceStatus: Int? get() = (this as? ResponseException)?.response?.status?.value
