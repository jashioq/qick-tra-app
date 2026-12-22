package com.jan.quicktra.ui.glass

import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.ShaderBrush
import androidx.compose.ui.graphics.asComposeShader
import org.jetbrains.skia.RuntimeEffect
import org.jetbrains.skia.RuntimeShaderBuilder

internal actual fun createPlatformShader(source: String): PlatformShader? = IosShader(source)

private class IosShader(source: String) : PlatformShader {
    private val builder = RuntimeShaderBuilder(RuntimeEffect.makeForShader(source))

    override fun setUniform(name: String, value: Float) = builder.uniform(name, value)

    override fun setUniform(name: String, x: Float, y: Float) = builder.uniform(name, x, y)

    override fun setUniform(name: String, x: Float, y: Float, z: Float) =
        builder.uniform(name, x, y, z)

    // A Skia shader cannot change, so each set of uniforms needs a new one.
    override fun toBrush(): Brush = ShaderBrush(builder.makeShader().asComposeShader())
}
