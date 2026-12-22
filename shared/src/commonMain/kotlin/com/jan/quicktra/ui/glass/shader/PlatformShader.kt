package com.jan.quicktra.ui.glass.shader

import androidx.compose.ui.graphics.Brush

/** A custom shader: AGSL on Android, SkSL on iOS. */
internal interface PlatformShader {
    fun setUniform(name: String, value: Float)
    fun setUniform(name: String, x: Float, y: Float)
    fun setUniform(name: String, x: Float, y: Float, z: Float)

    /** A brush that draws with the uniforms set so far. */
    fun toBrush(): Brush
}

/** Null where the platform cannot run custom shaders (Android below 13). */
internal expect fun createPlatformShader(source: String): PlatformShader?
