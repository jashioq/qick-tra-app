package com.jan.quicktra.ui.glass

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope

/** Draws the light on the frosted sheet. All sizes are in pixels. */
internal fun DrawScope.drawSheet(
    shader: PlatformShader,
    lightCenter: Offset,
    lightColor: Color,
    brightness: Float,
    reach: Float,
    grainSize: Float,
    grainStrength: Float,
) {
    shader.setSheetUniforms(lightCenter, lightColor, brightness, reach, grainSize, grainStrength)
    drawRect(shader.toBrush())
}

/** What [SHEET_SOURCE] needs, for any shader built on it. */
internal fun PlatformShader.setSheetUniforms(
    lightCenter: Offset,
    lightColor: Color,
    brightness: Float,
    reach: Float,
    grainSize: Float,
    grainStrength: Float,
) {
    setUniform("light", lightCenter.x, lightCenter.y)
    setUniform("lightColor", lightColor.red, lightColor.green, lightColor.blue)
    setUniform("brightness", brightness)
    setUniform("reach", reach)
    setUniform("sheetColor", GLASS_COLOR.red, GLASS_COLOR.green, GLASS_COLOR.blue)
    setUniform("grainSize", grainSize)
    setUniform("grainStrength", grainStrength)
}

// The frosted sheet with the light behind it. Grain is computed for every pixel, so there is no
// texture tile that could visibly repeat.
internal const val SHEET_SOURCE = """
uniform float2 light;
uniform float3 lightColor;
uniform float brightness;
uniform float reach;
uniform float3 sheetColor;
uniform float grainSize;
uniform float grainStrength;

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

// The soft light on the sheet, without grain. Must match drawGlow.
float3 sheet(float2 point) {
    float distance = length(point - light) / reach;
    float edge = exp(-4.0);
    float amount = max(exp(-4.0 * distance * distance) - edge, 0.0) / (1.0 - edge);
    float level = clamp(brightness, 0.01, 1.0);
    float alpha = 0.9 * level * amount / (level + amount * (1.0 - level));
    float3 tint = mix(lightColor, float3(1.0), 0.25 * amount * amount);
    return mix(sheetColor, tint, alpha);
}

// The grain of the frost, as seen on top of a color. With speckled at 0 there is no grain, only the
// haze it adds up to, so that a smooth patch is as bright as a grainy one. The surface catches the
// light: the grain is clear near the source and faint in the dark.
float3 frosted(float3 color, float2 point, float speckled) {
    float distance = length(point - light) / reach;
    float speckle = grain(point / grainSize);
    float visibility = grainStrength * (0.25 + brightness * exp(-4.0 * distance * distance));
    float3 grainy = mix(color, float3(speckle > 0.0 ? 1.0 : 0.0), abs(speckle) * visibility * 2.0);
    float3 hazy = mix(color, float3(0.5), 0.15 * visibility * 2.0);
    return mix(hazy, grainy, speckled);
}

// A screen has only 256 steps per color, so a slow dark gradient would show as rings. Noise of up
// to one step, added before rounding, breaks them up without being visible itself.
float dither(float2 point) {
    return (random(point) + random(point + float2(71.7, 13.3)) - 1.0) / 255.0;
}
"""

internal const val SHEET_SHADER_SOURCE = SHEET_SOURCE + """
half4 main(float2 coord) {
    float3 color = frosted(sheet(coord), coord, 1.0) + dither(coord);
    return half4(float4(clamp(color, 0.0, 1.0), 1.0));
}
"""
