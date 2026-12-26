package com.jan.quicktra.domain.analytics

import com.jan.quicktra.domain.analytics.AnalyticsEvent.ScreenLeft
import com.jan.quicktra.domain.analytics.AnalyticsEvent.ScreenViewed
import com.jan.quicktra.fake.FakeAnalytics
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.time.Duration.Companion.seconds
import kotlin.time.TestTimeSource

class ScreenTrackerTest {

    private val analytics = FakeAnalytics()
    private val time = TestTimeSource()
    private val tracker = ScreenTracker(analytics, time)

    @Test
    fun measuresEachScreenUntilTheNextOne() {
        tracker.onForeground()
        tracker.onScreenShown(Screen.Translate)
        time += 3.seconds
        tracker.onScreenShown(Screen.Words)
        time += 2.seconds
        tracker.onScreenShown(Screen.Settings)

        assertEquals(
            listOf<AnalyticsEvent>(
                ScreenViewed(Screen.Translate, isReturn = false),
                ScreenLeft(Screen.Translate, 3.seconds, isBackground = false),
                ScreenViewed(Screen.Words, isReturn = false),
                ScreenLeft(Screen.Words, 2.seconds, isBackground = false),
                ScreenViewed(Screen.Settings, isReturn = false),
            ),
            analytics.events,
        )
    }

    @Test
    fun theBackgroundDoesNotCount() {
        tracker.onForeground()
        tracker.onScreenShown(Screen.Onboarding)
        time += 3.seconds
        tracker.onBackground()
        time += 60.seconds
        assertEquals(3.seconds, tracker.timeOnScreen)
        tracker.onForeground()
        time += 1.seconds

        assertEquals(4.seconds, tracker.timeOnScreen)
        assertEquals(
            listOf<AnalyticsEvent>(
                ScreenViewed(Screen.Onboarding, isReturn = false),
                ScreenLeft(Screen.Onboarding, 3.seconds, isBackground = true),
                ScreenViewed(Screen.Onboarding, isReturn = true),
            ),
            analytics.events,
        )
    }

    @Test
    fun aScreenThatIsThereBeforeTheAppIsVisibleIsViewedOnce() {
        tracker.onScreenShown(Screen.Translate)
        assertEquals(emptyList(), analytics.events)

        tracker.onForeground()
        tracker.onForeground()
        tracker.onScreenShown(Screen.Translate)

        assertEquals(listOf<AnalyticsEvent>(ScreenViewed(Screen.Translate, isReturn = false)), analytics.events)
    }
}
