package com.jan.quicktra.ui.glass.shader

import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.ShaderBrush
import androidx.compose.ui.graphics.asComposeShader
import org.jetbrains.skia.RuntimeEffect
import org.jetbrains.skia.RuntimeShaderBuilder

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

    // A Skia shader cannot change, so each set of uniforms needs a new one.
    override fun toBrush(): Brush = ShaderBrush(builder.makeShader().asComposeShader())
}
