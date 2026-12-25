package com.jan.quicktra.ui.glass

import androidx.compose.runtime.Stable
import androidx.compose.runtime.staticCompositionLocalOf

/**
 * What glass lies on, for all that belongs together: the screens, or a [GlassBottomSheet] with
 * everything on it. As it moves towards the light or away from it, all of that looks different.
 */
@Stable
internal class GlassSurface(
    /**
     * How much lighter it is than the frosted sheet behind the screens, even far from the light. 0 is
     * the same, 1 is the color of the light.
     */
    val paleness: Float = 0f,
    /**
     * 0 is the usual distance to the light. At 1 it is near: brighter, with stronger reflections. At
     * -1 it is far: darker, with a dim light. Either way the light looks larger. Only read while
     * drawing.
     */
    val nearness: () -> Float = { 0f },
)

internal val LocalGlassSurface = staticCompositionLocalOf { GlassSurface() }
