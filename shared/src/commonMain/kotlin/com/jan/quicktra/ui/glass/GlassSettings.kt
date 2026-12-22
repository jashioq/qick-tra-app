package com.jan.quicktra.ui.glass

import androidx.compose.runtime.Immutable
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/** Everything you can tune about [FrostedGlass]. Change the defaults here. */
@Immutable
data class GlassSettings(
    // Frost
    /** Size of one grain. Smaller is finer. */
    val grainSize: Dp = 0.1.dp,
    /** How visible the grain is. 0 turns the frost off, 0.2 is very rough. */
    val grainStrength: Float = 0.1f,

    // Light
    /** How far the glow reaches from its center. It never changes while running. */
    val lightRadius: Dp = 500.dp,
    /** Brightness at the center drifts inside this range, 0..1. Use `1f..1f` to keep it steady. */
    val brightness: ClosedFloatingPointRange<Float> = 0.4f..0.4f,
    /** Colors drift inside this range of hues, 0..360. */
    val hue: ClosedFloatingPointRange<Float> = 170f..330f,

    // Speed: 1 is normal, 2 is twice as fast, 0 stands still.
    val movementSpeed: Float = 5f,
    val colorSpeed: Float = 1f,
    val brightnessSpeed: Float = 1f,
)
