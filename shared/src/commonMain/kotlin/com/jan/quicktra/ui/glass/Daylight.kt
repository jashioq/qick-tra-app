package com.jan.quicktra.ui.glass

import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import kotlin.math.PI
import kotlin.math.cos
import kotlin.time.Clock
import kotlin.time.Duration.Companion.minutes
import kotlinx.coroutines.delay
import kotlinx.datetime.LocalTime
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime

/**
 * The color of the light over the day. It goes from [cold] through [white] to [warm] and the same
 * way back, in 12 hours each. Every color blends into the next without a break.
 */
@Immutable
data class Daylight(
    val cold: Color = Color.hsv(hue = 214f, saturation = 0.55f, value = 0.9f),
    val white: Color = Color.hsv(hue = 220f, saturation = 0.05f, value = 0.8f),
    val warm: Color = Color.hsv(hue = 32f, saturation = 0.78f, value = 0.95f),
    /** The hour at which it is warmest. It is coldest 12 hours later, and white halfway. */
    val warmestHour: Float = 22f,
) {
    fun colorAt(time: LocalTime): Color {
        val hour = time.toSecondOfDay() / 3_600f
        // 1 at the warmest hour, -1 at the coldest.
        val warmth = cos(2f * PI.toFloat() * (hour - warmestHour) / 24f)
        return if (warmth >= 0f) lerp(white, warm, warmth) else lerp(white, cold, -warmth)
    }
}

/** The color of the [daylight] at the local time of the phone. Follows the clock. */
@Composable
fun rememberDaylightColor(daylight: Daylight = Daylight()): Color {
    val lifecycleOwner = LocalLifecycleOwner.current
    var color by remember(daylight) { mutableStateOf(daylight.colorAt(localTime())) }

    LaunchedEffect(daylight, lifecycleOwner) {
        // Starts over when the app comes back, which can be hours later.
        lifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
            while (true) {
                color = daylight.colorAt(localTime())
                // Too short for the change to be seen.
                delay(1.minutes)
            }
        }
    }
    return color
}

private fun localTime() = Clock.System.now().toLocalDateTime(TimeZone.currentSystemDefault()).time
