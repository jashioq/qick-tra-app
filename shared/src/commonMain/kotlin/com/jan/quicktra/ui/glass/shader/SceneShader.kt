package com.jan.quicktra.ui.glass.shader

import androidx.compose.ui.unit.Density
import com.jan.quicktra.ui.glass.GlassSceneState

/** Sets everything [SCENE_SOURCE] needs. */
internal fun PlatformShader.setSceneUniforms(scene: GlassSceneState, density: Density) {
    val light = scene.light
    val frost = scene.frost
    with(density) {
        setUniform(
            "light",
            light.position.x * scene.size.width,
            light.position.y * scene.size.height,
        )
        setUniform("lightColor", light.color.red, light.color.green, light.color.blue)
        setUniform("brightness", light.brightness)
        setUniform("lightRadius", light.radius.toPx())
        setUniform("lightDepth", light.depth.toPx())
        setUniform("sheetColor", frost.color.red, frost.color.green, frost.color.blue)
        setUniform("grainSize", frost.grainSize.toPx())
        setUniform("grainStrength", frost.grainStrength)
    }
}

// The start of every glass shader: the light and the frosted sheet in front of it. All sizes are in
// pixels and all points are measured from the top left corner of the scene.
//
// Grain is computed for every pixel, so there is no texture tile that could visibly repeat.
internal const val SCENE_SOURCE = """
uniform float2 light;
uniform float3 lightColor;
uniform float brightness;
uniform float lightRadius;
uniform float lightDepth;
uniform float3 sheetColor;
uniform float grainSize;
uniform float grainStrength;

// How much of the full light the sheet lets through at a brightness of 1.
const float NORMAL_LEVEL = 0.4;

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

// The soft light on the sheet, without grain. Brightness mostly changes the center and leaves the
// faint outer part alone, so a dimmer light does not look smaller.
float3 sheet(float2 point) {
    float distance = length(point - light) / lightRadius;
    // A bell curve from 1 at the center to 0 at the radius.
    float edge = exp(-4.0);
    float amount = max(exp(-4.0 * distance * distance) - edge, 0.0) / (1.0 - edge);
    // Kept just above 0, where the division below would fail. That is still too dark to see.
    float level = clamp(NORMAL_LEVEL * brightness, 0.0001, 1.0);
    float alpha = 0.9 * level * amount / (level + amount * (1.0 - level));
    // Whiter towards the center.
    float3 tint = mix(lightColor, float3(1.0), 0.25 * amount * amount);
    return mix(sheetColor, tint, alpha);
}

// How visible the grain of the frost is. The surface catches the light: the grain is clear near the
// source and faint in the dark.
float graininess(float2 point) {
    float distance = length(point - light) / lightRadius;
    float lit = NORMAL_LEVEL * brightness * exp(-4.0 * distance * distance);
    return grainStrength * (0.25 + lit);
}

// A color without grain, only with the haze it adds up to, so that a smooth patch is as bright as a
// grainy one.
float3 hazy(float3 color, float2 point) {
    return mix(color, float3(0.5), 0.15 * graininess(point) * 2.0);
}

// The grain of the frost, as seen on top of a color. With speckled at 0 it is only hazy.
float3 frosted(float3 color, float2 point, float speckled) {
    float speckle = grain(point / grainSize);
    float3 grainy = mix(color, float3(speckle > 0.0 ? 1.0 : 0.0), abs(speckle) * graininess(point) * 2.0);
    return mix(hazy(color, point), grainy, speckled);
}

// A screen has only 256 steps per color, so a slow dark gradient would show as rings. Noise of up
// to one step, added before rounding, breaks them up without being visible itself.
float dither(float2 point) {
    return (random(point) + random(point + float2(71.7, 13.3)) - 1.0) / 255.0;
}
"""
