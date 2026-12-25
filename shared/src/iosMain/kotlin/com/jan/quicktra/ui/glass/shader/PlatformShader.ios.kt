package com.jan.quicktra.ui.glass.shader

import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.RenderEffect
import androidx.compose.ui.graphics.ShaderBrush
import androidx.compose.ui.graphics.asComposeImageBitmap
import androidx.compose.ui.graphics.asComposeRenderEffect
import androidx.compose.ui.graphics.asComposeShader
import androidx.compose.ui.graphics.asSkiaBitmap
import kotlin.math.ceil
import org.jetbrains.skia.Bitmap
import org.jetbrains.skia.Canvas
import org.jetbrains.skia.ColorAlphaType
import org.jetbrains.skia.ColorType
import org.jetbrains.skia.FilterTileMode
import org.jetbrains.skia.Image
import org.jetbrains.skia.ImageFilter
import org.jetbrains.skia.ImageInfo
import org.jetbrains.skia.Paint
import org.jetbrains.skia.Rect
import org.jetbrains.skia.RuntimeEffect
import org.jetbrains.skia.RuntimeShaderBuilder
import org.jetbrains.skia.SamplingMode

internal actual fun createPlatformShader(source: String): PlatformShader? =
    IosShader(effects.getOrPut(source) { RuntimeEffect.makeForShader(source) })

// Compiled once per source, however many components use it. Only touched on the main thread.
private val effects = mutableMapOf<String, RuntimeEffect>()

private class IosShader(effect: RuntimeEffect) : PlatformShader {
    private val builder = RuntimeShaderBuilder(effect)

    override fun setUniform(name: String, value: Float) = builder.uniform(name, value)

    override fun setUniform(name: String, x: Float, y: Float) = builder.uniform(name, x, y)

    override fun setUniform(name: String, x: Float, y: Float, z: Float) =
        builder.uniform(name, x, y, z)

    override fun setImage(name: String, image: ImageBitmap) = builder.child(
        name,
        image.asSkiaBitmap()
            .makeShader(FilterTileMode.DECAL, FilterTileMode.DECAL, SamplingMode.LINEAR),
    )

    // A Skia shader cannot change, so each set of uniforms needs a new one.
    override fun toBrush(): Brush = ShaderBrush(builder.makeShader().asComposeShader())

    override fun toEffect(sharp: String, blurs: Map<String, Float>): RenderEffect =
        ImageFilter.makeRuntimeShader(
            builder,
            shaderNames = arrayOf(sharp, *blurs.keys.toTypedArray()),
            // Null is the layer itself.
            inputs = arrayOf(
                null,
                *blurs.values.map { ImageFilter.makeBlur(it, it, FilterTileMode.CLAMP) }.toTypedArray(),
            ),
        ).asComposeRenderEffect()
}

internal actual fun ImageBitmap.blurred(sigma: Float, margin: Int, scale: Float): ImageBitmap {
    val result = Bitmap()
    val info = ImageInfo(
        width = ceil((width + 2 * margin) * scale).toInt(),
        height = ceil((height + 2 * margin) * scale).toInt(),
        colorType = ColorType.ALPHA_8,
        alphaType = ColorAlphaType.PREMUL,
    )
    result.allocPixels(info)
    result.erase(0)
    // Immutable bitmaps are shared with images and shaders. Others are copied for each.
    val image = Image.makeFromBitmap(asSkiaBitmap().setImmutable())
    val filter = ImageFilter.makeBlur(sigma, sigma, FilterTileMode.DECAL)
    val paint = Paint().apply { imageFilter = filter }
    val canvas = Canvas(result)
    canvas.scale(scale, scale)
    val place = Rect.makeXYWH(margin.toFloat(), margin.toFloat(), width.toFloat(), height.toFloat())
    val whole = Rect.makeWH(width.toFloat(), height.toFloat())
    canvas.drawImageRect(image, whole, place, SamplingMode.LINEAR, paint, strict = false)
    canvas.close()
    paint.close()
    filter.close()
    image.close()
    result.setImmutable()
    return result.asComposeImageBitmap()
}
