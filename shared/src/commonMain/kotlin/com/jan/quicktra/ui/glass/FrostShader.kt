package com.jan.quicktra.ui.glass

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.drawscope.DrawScope

/** Draws the frosted surface over the light. All sizes are in pixels. */
internal fun DrawScope.drawFrost(
    shader: PlatformShader,
    lightCenter: Offset,
    lightRadius: Float,
    brightness: Float,
    grainSize: Float,
    grainStrength: Float,
) {
    shader.setUniform("light", lightCenter.x, lightCenter.y)
    shader.setUniform("radius", lightRadius)
    shader.setUniform("brightness", brightness)
    shader.setUniform("grainSize", grainSize)
    shader.setUniform("grainStrength", grainStrength)
    drawRect(shader.toBrush())
}

// Grain from about -0.6 to 0.6 at a point measured in grains. Shared by the glass and what sits on it.
internal const val GRAIN_NOISE_SOURCE = """
float random(float2 cell) {
    float3 p = fract(float3(cell.xyx) * 0.1031);
    p += dot(p, p.yzx + 33.33);
    return fract((p.x + p.y) * p.z);
}

// Smooth noise from -0.5 to 0.5.
float noise(float2 point) {
    float2 cell = floor(point);
    float2 f = fract(point);
    f = f * f * (3.0 - 2.0 * f);
    float top = mix(random(cell), random(cell + float2(1.0, 0.0)), f.x);
    float bottom = mix(random(cell + float2(0.0, 1.0)), random(cell + float2(1.0, 1.0)), f.x);
    return mix(top, bottom, f.y) - 0.5;
}

float grain(float2 point) {
    // Turned against each other, so the two noise grids never line up.
    float2 turned = float2(0.8 * point.x - 0.6 * point.y, 0.6 * point.x + 0.8 * point.y);
    return noise(point) * 0.75 + noise(turned / 3.5) * 0.45;
}
"""

// Every pixel computes its own noise, so there is no texture tile that could visibly repeat.
internal const val FROST_SHADER_SOURCE = """
uniform float2 light;
uniform float radius;
uniform float brightness;
uniform float grainSize;
uniform float grainStrength;
""" + GRAIN_NOISE_SOURCE + """
half4 main(float2 coord) {
    float speckle = grain(coord / grainSize);

    // The surface catches the light: clear near the source, faint in the dark.
    float toLight = length(coord - light) / radius;
    float visibility = grainStrength * (0.25 + brightness * exp(-4.0 * toLight * toLight));

    // Premultiplied: positive speckles lighten, negative ones darken.
    float alpha = abs(speckle) * visibility * 2.0;
    float white = speckle > 0.0 ? alpha : 0.0;
    return half4(white, white, white, alpha);
}
"""
