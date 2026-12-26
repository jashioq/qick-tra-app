package com.jan.quicktra.ui.glass

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.onPlaced
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * Shows normal content, such as text, only as bright as the light of the [GlassScene] makes it: fully
 * near the light, and down to [dimmest] further away than [radius]. It follows the light as it moves.
 */
@Composable
internal fun Modifier.litByScene(dimmest: Float = 0.35f, radius: Dp = 380.dp): Modifier {
    val scene = LocalGlassScene.current
    var topLeft by remember { mutableStateOf(Offset.Zero) }
    return this
        .onPlaced { topLeft = scene.positionOf(it) }
        // A layer of its own, or it would take away from what is behind the content as well.
        .graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }
        .drawWithContent {
            drawContent()
            val light = scene.light.position
            drawRect(
                brush = Brush.radialGradient(
                    0f to Color.White,
                    0.3f to Color.White.copy(alpha = 0.95f),
                    1f to Color.White.copy(alpha = dimmest),
                    center = Offset(light.x * scene.size.width, light.y * scene.size.height) - topLeft,
                    radius = radius.toPx(),
                ),
                blendMode = BlendMode.DstIn,
            )
        }
}
