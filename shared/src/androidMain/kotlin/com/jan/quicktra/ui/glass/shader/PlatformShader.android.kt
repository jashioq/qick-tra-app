package com.jan.quicktra.ui.glass.shader

import android.graphics.RuntimeShader
import android.os.Build
import androidx.annotation.RequiresApi
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.ShaderBrush

internal actual fun createPlatformShader(source: String): PlatformShader? =
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) AndroidShader(source) else null

@RequiresApi(Build.VERSION_CODES.TIRAMISU)
private class AndroidShader(source: String) : PlatformShader {
    private val shader = RuntimeShader(source)
    private val brush = ShaderBrush(shader)

    override fun setUniform(name: String, value: Float) = shader.setFloatUniform(name, value)

    override fun setUniform(name: String, x: Float, y: Float) = shader.setFloatUniform(name, x, y)

    override fun setUniform(name: String, x: Float, y: Float, z: Float) =
        shader.setFloatUniform(name, x, y, z)

    override fun toBrush(): Brush = brush
}
