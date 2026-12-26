package com.jan.quicktra.data.analytics

import com.jan.quicktra.domain.analytics.AnalyticsEvent.FromSwift
import com.jan.quicktra.domain.analytics.LaunchClock
import com.jan.quicktra.domain.model.Language
import com.jan.quicktra.fake.FakeSettingsRepository
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.time.Clock
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Instant
import kotlin.time.TestTimeSource
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest

@OptIn(ExperimentalCoroutinesApi::class)
class DefaultAnalyticsTest {

    @Test
    fun everyEventHasItsTimeAndTheLanguagesAndTheyStayInOrder() = runTest {
        val sent = mutableListOf<TrackedEvent>()
        val time = TestTimeSource()
        var now = 1_000L
        val settings = FakeSettingsRepository().apply { translationLanguage.value = Language.Polish }
        val analytics = DefaultAnalytics(
            sender = { sent += it },
            settingsRepository = settings,
            launchClock = LaunchClock(time),
            scope = backgroundScope,
            clock = object : Clock {
                override fun now() = Instant.fromEpochMilliseconds(now)
            },
        )

        time += 500.milliseconds
        analytics.track(FromSwift("first", mapOf("a" to "b")))
        time += 250.milliseconds
        now = 1_250
        analytics.track(FromSwift("second", emptyMap()))
        runCurrent()

        val languages = mapOf("app_language_setting" to "en", "translation_language_setting" to "pl")
        assertEquals(
            listOf(
                TrackedEvent("first", 1_000, mapOf("a" to "b", "since_launch_ms" to 500L) + languages),
                TrackedEvent("second", 1_250, mapOf("since_launch_ms" to 750L) + languages),
            ),
            sent,
        )
    }
}
