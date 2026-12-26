package com.jan.quicktra.presentation.onboarding

import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.util.lerp

// An edge sweeps over a text from the left. What is heard fades out in front of it, and right behind
// that, what is written fades in. Both are masks for a layer, to be drawn with BlendMode.DstIn.

/** Leaves what is right of [edge]. */
internal fun heardMask(edge: Float, fade: Float) =
    Brush.horizontalGradient(0f to Color.Transparent, 1f to Color.White, startX = edge - fade, endX = edge)

/** Leaves what is left of [edge], without overlapping the other. */
internal fun writtenMask(edge: Float, fade: Float) =
    Brush.horizontalGradient(0f to Color.White, 1f to Color.Transparent, startX = edge - 2f * fade, endX = edge - fade)

/** Where the edge is once [turned] of what is between [left] and [right] has been swept over. */
internal fun sweepEdge(left: Float, right: Float, fade: Float, turned: Float): Float =
    lerp(left, right + 2f * fade, turned)

internal fun Modifier.sweptOut(fade: Float, contentAlpha: Float, turned: () -> Float) = this
    .graphicsLayer {
        alpha = contentAlpha
        compositingStrategy = CompositingStrategy.Offscreen
    }
    .drawWithContent {
        val progress = turned()
        if (progress >= 1f) return@drawWithContent
        drawContent()
        val edge = sweepEdge(0f, size.width, fade, progress)
        if (progress > 0f) drawRect(heardMask(edge, fade), blendMode = BlendMode.DstIn)
    }

internal fun Modifier.sweptIn(fade: Float, turned: () -> Float) = this
    .graphicsLayer {
        compositingStrategy = if (turned() < 1f) CompositingStrategy.Offscreen else CompositingStrategy.Auto
    }
    .drawWithContent {
        val progress = turned()
        if (progress <= 0f) return@drawWithContent
        drawContent()
        val edge = sweepEdge(0f, size.width, fade, progress)
        if (progress < 1f) drawRect(writtenMask(edge, fade), blendMode = BlendMode.DstIn)
    }
