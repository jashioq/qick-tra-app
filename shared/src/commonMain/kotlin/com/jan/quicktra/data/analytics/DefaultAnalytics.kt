package com.jan.quicktra.data.analytics

import com.jan.quicktra.domain.analytics.Analytics
import com.jan.quicktra.domain.analytics.AnalyticsEvent
import com.jan.quicktra.domain.analytics.LaunchClock
import com.jan.quicktra.domain.repository.SettingsRepository
import kotlin.time.Clock
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

/** Adds to each event what all of them have. PostHog itself adds the version of the app and the phone. */
class DefaultAnalytics(
    private val sender: EventSender,
    private val settingsRepository: SettingsRepository,
    private val launchClock: LaunchClock,
    scope: CoroutineScope,
    private val clock: Clock = Clock.System,
) : Analytics {

    // Reading the languages takes a moment, and the events have to stay in order.
    private val events = Channel<TrackedEvent>(Channel.UNLIMITED)

    init {
        scope.launch {
            for (event in events) sender.send(event.copy(properties = event.properties + languages()))
        }
    }

    override fun track(event: AnalyticsEvent) {
        events.trySend(
            TrackedEvent(
                name = event.name,
                timestampMillis = clock.now().toEpochMilliseconds(),
                properties = event.properties + ("since_launch_ms" to launchClock.sinceLaunch.inWholeMilliseconds),
            ),
        )
    }

    private suspend fun languages() = mapOf(
        "app_language_setting" to settingsRepository.appLanguage.first().code,
        "translation_language_setting" to settingsRepository.translationLanguage.first().code,
    )
}
