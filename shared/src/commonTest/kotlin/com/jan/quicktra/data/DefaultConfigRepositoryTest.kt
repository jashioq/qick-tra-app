package com.jan.quicktra.data

import com.jan.quicktra.data.config.toAppConfig
import com.jan.quicktra.data.repository.DefaultConfigRepository
import com.jan.quicktra.domain.model.AppConfig
import com.jan.quicktra.domain.model.AppUpdate
import com.jan.quicktra.fake.FakeDataStore
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFails
import kotlin.test.assertTrue
import kotlin.time.Instant
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest

class DefaultConfigRepositoryTest {

    private val dataStore = FakeDataStore()
    private var load: () -> AppConfig = { CONFIG }

    private fun repository() = DefaultConfigRepository(dataStore, remoteSource = { load() })

    @Test
    fun hasTheDefaultsUntilOneIsLoadedAndThenKeepsIt() = runTest {
        assertEquals(AppConfig(), repository().config.first())

        repository().refresh().getOrThrow()

        // As after a restart.
        assertEquals(CONFIG, repository().config.first())
    }

    @Test
    fun aFailureKeepsTheLastOne() = runTest {
        repository().refresh().getOrThrow()
        load = { throw IllegalStateException("offline") }

        assertTrue(repository().refresh().isFailure)
        assertEquals(CONFIG, repository().config.first())
    }

    @Test
    fun readsEveryFormThatAPayloadComesIn() {
        assertEquals(AppConfig(), null.toAppConfig())
        val json = """{"update":{"versions":["1.0","1.1"],"showFrom":"$SHOW","forceFrom":"$FORCE"},"other":1}"""
        assertEquals(CONFIG, json.toAppConfig())
        val update = mapOf("versions" to listOf("1.0", "1.1"), "showFrom" to SHOW, "forceFrom" to FORCE)
        assertEquals(CONFIG, mapOf("update" to update, "other" to 1L).toAppConfig())
        assertEquals(AppConfig(), emptyMap<String, Any>().toAppConfig())
    }

    @Test
    fun theTextsOfAnUpdateAreRead() {
        val update = mapOf("versions" to listOf("1.0", "1.1"), "showFrom" to SHOW, "forceFrom" to FORCE)
        val texts = mapOf("header" to mapOf("en" to "Header", "pl" to "Nagłówek"), "details" to mapOf("en" to "Details"))
        val expected = CONFIG.update!!.copy(
            header = mapOf("en" to "Header", "pl" to "Nagłówek"),
            details = mapOf("en" to "Details"),
        )
        assertEquals(AppConfig(expected), mapOf("update" to update + texts).toAppConfig())
    }

    /** A typing error must not let everybody in or lock everybody out: the last config stays. */
    @Test
    fun aPayloadWithAnErrorIsNotRead() {
        val update = mapOf("versions" to listOf("1.0"), "showFrom" to SHOW, "forceFrom" to FORCE)
        assertFails { mapOf("update" to update + ("forceFrom" to "tomorrow")).toAppConfig() }
        assertFails { mapOf("update" to update - "showFrom").toAppConfig() }
        assertFails { mapOf("update" to update + ("versions" to "1.0")).toAppConfig() }
    }

    private companion object {
        const val SHOW = "2027-01-10T18:00:00+01:00"
        const val FORCE = "2027-01-17T18:00:00+01:00"
        val CONFIG = AppConfig(
            AppUpdate(
                versions = listOf("1.0", "1.1"),
                showFrom = Instant.parse("2027-01-10T17:00:00Z"),
                forceFrom = Instant.parse("2027-01-17T17:00:00Z"),
            ),
        )
    }
}
