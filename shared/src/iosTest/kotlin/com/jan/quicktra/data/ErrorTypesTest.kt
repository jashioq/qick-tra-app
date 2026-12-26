package com.jan.quicktra.data

import com.jan.quicktra.data.analytics.errorType
import com.jan.quicktra.data.network.createHttpClient
import com.jan.quicktra.domain.analytics.ErrorType
import io.ktor.client.engine.darwin.Darwin
import io.ktor.client.request.get
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFails
import kotlinx.coroutines.test.runTest

class ErrorTypesTest {

    /** With the real engine, because what it throws is its own. */
    @Test
    fun aServiceThatCannotBeReachedIsANetworkError() = runTest {
        // Nothing listens there.
        val error = createHttpClient(Darwin.create()).use { client -> assertFails { client.get("https://127.0.0.1:1/") } }

        assertEquals(ErrorType.Network, error.errorType(), "$error")
    }
}
