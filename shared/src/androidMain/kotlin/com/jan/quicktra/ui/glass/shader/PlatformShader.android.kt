package com.jan.quicktra.ui.glass.shader

import android.graphics.Bitmap
import android.graphics.BitmapShader
import android.graphics.BlurMaskFilter
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.RenderEffect as AndroidRenderEffect
import android.graphics.RuntimeShader
import android.graphics.Shader
import android.os.Build
import androidx.annotation.RequiresApi
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.RenderEffect
import androidx.compose.ui.graphics.ShaderBrush
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.graphics.asComposeRenderEffect
import androidx.compose.ui.graphics.asImageBitmap
import kotlin.math.ceil

internal actual fun createPlatformShader(source: String): PlatformShader? =
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) AndroidShader(source) else null

@RequiresApi(Build.VERSION_CODES.TIRAMISU)
private class AndroidShader(source: String) : PlatformShader {
    // Android hands a shader only one version of a layer, see toEffect.
    private val shader = RuntimeShader(source.replace(Regex("\\b(soft|blurred)\\.eval"), "sharp.eval"))
    private val brush = ShaderBrush(shader)

    override fun setUniform(name: String, value: Float) = shader.setFloatUniform(name, value)

    override fun setUniform(name: String, x: Float, y: Float) = shader.setFloatUniform(name, x, y)

    override fun setUniform(name: String, x: Float, y: Float, z: Float) =
        shader.setFloatUniform(name, x, y, z)

    override fun setImage(name: String, image: ImageBitmap) = shader.setInputShader(
        name,
        BitmapShader(image.asAndroidBitmap(), Shader.TileMode.DECAL, Shader.TileMode.DECAL),
    )

    override fun toBrush(): Brush = brush

    // All of them are the one that is blurred the least.
    override fun toEffect(sharp: String, blurs: Map<String, Float>): RenderEffect {
        val sigma = blurs.values.min()
        val blur = AndroidRenderEffect.createBlurEffect(sigma, sigma, Shader.TileMode.CLAMP)
        return AndroidRenderEffect.createChainEffect(
            AndroidRenderEffect.createRuntimeShaderEffect(shader, sharp),
            blur,
        ).asComposeRenderEffect()
    }
}

internal actual fun ImageBitmap.blurred(sigma: Float, margin: Int, scale: Float): ImageBitmap {
    // The filter turns a radius into a sigma of 0.577 * radius + 0.5.
    val radius = ((sigma - 0.5f) / 0.57735f).coerceAtLeast(0.1f)
    val paint = Paint().apply { maskFilter = BlurMaskFilter(radius, BlurMaskFilter.Blur.NORMAL) }
    val offset = IntArray(2)
    val blurred = asAndroidBitmap().extractAlpha(paint, offset)
    val result = Bitmap.createBitmap(
        ceil((width + 2 * margin) * scale).toInt(),
        ceil((height + 2 * margin) * scale).toInt(),
        Bitmap.Config.ARGB_8888,
    )
    val canvas = Canvas(result)
    canvas.scale(scale, scale)
    val smooth = Paint(Paint.FILTER_BITMAP_FLAG)
    canvas.drawBitmap(blurred, (margin + offset[0]).toFloat(), (margin + offset[1]).toFloat(), smooth)
    return result.asImageBitmap()
}
