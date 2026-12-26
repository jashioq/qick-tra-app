package com.jan.quicktra

import com.jan.quicktra.domain.analytics.Analytics
import com.jan.quicktra.domain.analytics.AnalyticsEvent
import org.koin.mp.KoinPlatform

/**
 * Sends an event that only exists in Swift: `TrackFromSwiftKt.trackEvent(name:properties:)`. Only after
 * `setUpKoin`. Everything in shared code uses [Analytics].
 */
fun trackEvent(name: String, properties: Map<String, Any>) =
    KoinPlatform.getKoin().get<Analytics>().track(AnalyticsEvent.FromSwift(name, properties))
