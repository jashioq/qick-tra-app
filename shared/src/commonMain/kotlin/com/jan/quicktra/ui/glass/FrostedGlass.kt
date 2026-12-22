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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Canvas
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.ImageShader
import androidx.compose.ui.graphics.Paint
import androidx.compose.ui.graphics.ShaderBrush
import androidx.compose.ui.graphics.TileMode
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.unit.toSize
import kotlin.random.Random

/** The light behind the nearest [FrostedGlass], for anything placed on it. */
val LocalAmbientLight = staticCompositionLocalOf<AmbientLightState> {
    error("LocalAmbientLight is only available inside FrostedGlass")
}

private val GLASS_COLOR = Color(0xFF0B0D12)
private val FROST_VEIL = Color.White.copy(alpha = 0.04f)

// Reach of the glow, relative to the longer side of the glass.
private const val GLOW_RADIUS = 0.75f

/**
 * A sheet of frosted glass with a light moving behind it.
 *
 * Nothing is blurred live: a soft gradient already looks like diffused light and costs very little.
 */
@Composable
fun FrostedGlass(
    modifier: Modifier = Modifier,
    lightState: AmbientLightState = rememberAmbientLightState(),
    content: @Composable BoxScope.() -> Unit = {},
) {
    val grain = remember { frostGrain() }

    CompositionLocalProvider(LocalAmbientLight provides lightState) {
        Box(
            modifier = modifier
                .fillMaxSize()
                .onSizeChanged { lightState.glassSize = it.toSize() }
                .drawBehind {
                    val light = lightState.light
                    val color = light.color
                    val strength = light.brightness

                    drawRect(GLASS_COLOR)
                    drawRect(
                        Brush.radialGradient(
                            0f to lerp(color, Color.White, 0.25f).copy(alpha = 0.9f * strength),
                            0.25f to color.copy(alpha = 0.55f * strength),
                            0.6f to color.copy(alpha = 0.18f * strength),
                            1f to color.copy(alpha = 0f),
                            center = Offset(
                                light.position.x * size.width,
                                light.position.y * size.height,
                            ),
                            radius = size.maxDimension * GLOW_RADIUS,
                        ),
                    )
                    drawRect(FROST_VEIL)
                    drawRect(grain)
                },
            content = content,
        )
    }
}

/** Fine static speckle that gives the surface its frosted texture. Built once, then tiled. */
private fun frostGrain(): ShaderBrush {
    val tileSize = 192
    val grainSize = 2
    val tile = ImageBitmap(tileSize, tileSize)
    val canvas = Canvas(tile)
    val paint = Paint().apply { isAntiAlias = false }
    val random = Random(seed = 7)

    for (x in 0 until tileSize step grainSize) {
        for (y in 0 until tileSize step grainSize) {
            val shade = if (random.nextBoolean()) Color.White else Color.Black
            paint.color = shade.copy(alpha = random.nextFloat() * 0.07f)
            canvas.drawRect(
                left = x.toFloat(),
                top = y.toFloat(),
                right = (x + grainSize).toFloat(),
                bottom = (y + grainSize).toFloat(),
                paint = paint,
            )
        }
    }
    return ShaderBrush(ImageShader(tile, TileMode.Repeated, TileMode.Repeated))
}
