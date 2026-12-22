package com.jan.quicktra.ui.glass

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.unit.toSize

/** The light behind the nearest [FrostedGlass], for anything placed on it. */
val LocalAmbientLight = staticCompositionLocalOf<AmbientLightState> {
    error("LocalAmbientLight is only available inside FrostedGlass")
}

internal val GLASS_COLOR = Color(0xFF0B0D12)

/**
 * A sheet of frosted glass with a light moving behind it. Tune it with [GlassSettings].
 *
 * Nothing is blurred live: a soft gradient already looks like diffused light and costs very little.
 */
@Composable
fun FrostedGlass(
    modifier: Modifier = Modifier,
    settings: GlassSettings = GlassSettings(),
    content: @Composable BoxScope.() -> Unit = {},
) {
    val lightState = rememberAmbientLightState(settings)
    val sheetShader = remember { createPlatformShader(SHEET_SHADER_SOURCE) }

    CompositionLocalProvider(LocalAmbientLight provides lightState) {
        Box(
            modifier = modifier
                .fillMaxSize()
                .onSizeChanged { lightState.glassSize = it.toSize() }
                .drawBehind {
                    val light = lightState.light
                    val center = light.positionIn(size)
                    val radius = settings.lightRadius.toPx()

                    if (sheetShader != null) {
                        drawSheet(
                            shader = sheetShader,
                            lightCenter = center,
                            lightColor = light.color,
                            brightness = light.brightness,
                            reach = radius,
                            grainSize = settings.grainSize.toPx(),
                            grainStrength = settings.grainStrength,
                        )
                    } else {
                        // No custom shaders here (Android below 13): the glow alone, without frost.
                        drawRect(GLASS_COLOR)
                        drawGlow(center, radius, light.color, light.brightness)
                    }
                },
            content = content,
        )
    }
}
