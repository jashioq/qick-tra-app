package com.jan.quicktra.domain.analytics

import kotlin.time.Duration
import kotlin.time.TimeMark
import kotlin.time.TimeSource

/** What can be on the screen, as far as analytics are concerned. */
enum class Screen(val id: String) {
    Onboarding("onboarding"),
    Translate("translate"),
    Words("words"),
    Settings("settings"),
    TranslationDetails("translation_details"),
    WordDetails("word_details"),
    Legal("legal"),
    Screen2("screen2"),
    UpdateAvailable("update_available"),
    UpdateRequired("update_required"),
}

/**
 * Knows the screen that is shown, and measures how long. The time in the background doesn't count.
 *
 * Going to the background reports the screen as left, because the app may never come back from there. If it
 * does, the screen is reported as viewed again. Only for the main thread.
 */
class ScreenTracker(
    private val analytics: Analytics,
    private val timeSource: TimeSource = TimeSource.Monotonic,
) {
    private var screen: Screen? = null
    private var isForeground = false

    /** Null while nothing is measured. */
    private var viewedAt: TimeMark? = null

    /** On this screen before the last time in the background. */
    private var earlierTime = Duration.ZERO

    /** Spent on the current screen so far. */
    val timeOnScreen: Duration get() = earlierTime + (viewedAt?.elapsedNow() ?: Duration.ZERO)

    /** Showing the same screen again changes nothing. */
    fun onScreenShown(shown: Screen) {
        if (shown == screen) return
        stop(isBackground = false)
        screen = shown
        earlierTime = Duration.ZERO
        start(isReturn = false)
    }

    fun onForeground() {
        if (isForeground) return
        isForeground = true
        start(isReturn = earlierTime > Duration.ZERO)
    }

    fun onBackground() {
        stop(isBackground = true)
        isForeground = false
    }

    private fun start(isReturn: Boolean) {
        val current = screen ?: return
        if (!isForeground) return
        viewedAt = timeSource.markNow()
        analytics.track(AnalyticsEvent.ScreenViewed(current, isReturn))
    }

    private fun stop(isBackground: Boolean) {
        val current = screen ?: return
        val timeSpent = viewedAt?.elapsedNow() ?: return
        viewedAt = null
        earlierTime += timeSpent
        analytics.track(AnalyticsEvent.ScreenLeft(current, timeSpent, isBackground))
    }
}
