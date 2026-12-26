package com.jan.quicktra.data.analytics

import com.posthog.kmp.CaptureOptions
import com.posthog.kmp.PostHog
import com.posthog.kmp.PostHogConfig
import com.posthog.kmp.PostHogContext

/** PostHog stores events until they can be sent. */
class PostHogEventSender : EventSender {
    override fun send(event: TrackedEvent) = PostHog.capture(
        event = event.name,
        properties = event.properties,
        options = CaptureOptions { timestamp = event.timestampMillis },
    )
}

/**
 * Both events and the config need it. Everything that PostHog could collect by itself is off, except that the
 * app was installed, updated, opened or left.
 */
internal fun setUpPostHog(token: String, context: PostHogContext, sendsEvents: Boolean) {
    if (token.isEmpty()) return
    val config = PostHogConfig(token) {
        host = PostHogConfig.HOST_EU
        captureApplicationLifecycleEvents = sendsEvents
        // It would only see a single screen, because all of them are drawn by Compose.
        captureScreenViews = false
        captureDeepLinks = false
        capturePushNotificationSubscriptions = false
        capturePushNotificationOpened = false
        surveys = false
        // The config is loaded whenever the app comes to the foreground, which includes the start.
        preloadFeatureFlags = false
        sendFeatureFlagEvent = false
    }
    PostHog.setup(config, context)
}
