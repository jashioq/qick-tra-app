package com.jan.quicktra.ui.glass.shader

import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.RenderEffect

/** A custom shader: AGSL on Android, SkSL on iOS. */
internal interface PlatformShader {
    fun setUniform(name: String, value: Float)
    fun setUniform(name: String, x: Float, y: Float)
    fun setUniform(name: String, x: Float, y: Float, z: Float)

    /** Sets a `uniform shader`. It is transparent outside of [image]. */
    fun setImage(name: String, image: ImageBitmap)

    /** A brush that draws with the uniforms set so far. */
    fun toBrush(): Brush

    /**
     * An effect that draws a layer with the uniforms set so far. The shader gets what the layer shows
     * as the `uniform shader` called [sharp], and the same blurred for each of [blurs]: a name, and by
     * how many pixels.
     */
    fun toEffect(sharp: String, blurs: Map<String, Float>): RenderEffect
}

/** Null where the platform cannot run custom shaders (Android below 13). */
internal expect fun createPlatformShader(source: String): PlatformShader?

/**
 * The alpha of this image under a Gaussian blur, with room for it: [margin] more pixels on each side.
 * Has no color, and is [scale] times as big. [sigma] and [margin] are in pixels of this image, which
 * must not change afterwards.
 */
internal expect fun ImageBitmap.blurred(sigma: Float, margin: Int, scale: Float): ImageBitmap
