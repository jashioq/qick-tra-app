package com.jan.quicktra.ui.glass

import androidx.compose.animation.core.VectorConverter
import androidx.compose.animation.core.animate
import androidx.compose.animation.core.tween
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.launch

/** How [SpotlightEffect] changes the light while it has a [LightState.target] or is loading. */
@Immutable
data class Spotlight(
    /** The sheet gets no brighter above 2.5. Below that, a wider [radius] adds to the effect. */
    val brightness: Float = 1.8f,
    val radius: Dp = 675.dp,
    val brightenMillis: Int = 300,
    val dimMillis: Int = 1_500,
)

/**
 * Makes the [light] brighter and wider while it has a [LightState.target] or [LightState.isLoading].
 * Afterwards it goes back to what it was when this effect started.
 *
 * Put it where the light is created, not on a screen, so that the light also dims when the screen
 * that asked for it goes away.
 */
@Composable
fun SpotlightEffect(light: LightState, spotlight: Spotlight = Spotlight()) {
    val normalBrightness = remember(light) { light.brightness }
    val normalRadius = remember(light) { light.radius }
    val bright = light.target != null || light.isLoading

    LaunchedEffect(light, spotlight, bright) {
        val millis = if (bright) spotlight.brightenMillis else spotlight.dimMillis
        launch {
            animate(
                initialValue = light.brightness,
                targetValue = if (bright) spotlight.brightness else normalBrightness,
                animationSpec = tween(millis),
            ) { value, _ -> light.brightness = value }
        }
        animate(
            typeConverter = Dp.VectorConverter,
            initialValue = light.radius,
            targetValue = if (bright) spotlight.radius else normalRadius,
            animationSpec = tween(millis),
        ) { value, _ -> light.radius = value }
    }
}
