package com.jan.quicktra.domain.analytics

/**
 * The only way to send an event. Repositories report what happened, ViewModels what the user did, and the
 * navigation which screen is shown. Swift has `trackEvent`.
 */
interface Analytics {
    /** Returns at once. The event gets the time of this call. */
    fun track(event: AnalyticsEvent)
}
