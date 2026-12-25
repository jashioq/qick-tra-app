package com.jan.quicktra.ui.glass.shader

/** The light that wells up in glass under a finger. Comes after [SCENE_SOURCE]. */
internal const val TOUCH_SOURCE = """
uniform float2 touch;
// 0 is off, and costs nothing.
uniform float touchGlow;
// How far the light has got, and how strong the wave is that it sends ahead.
uniform float touchReach;
uniform float touchWave;

// How much of the light there is at a point, about 0 to 1.
float touched(float2 point) {
    if (touchGlow <= 0.0) {
        return 0.0;
    }
    float away = length(point - touch) / touchReach;
    float front = (away - 1.0) * 3.0;
    return touchGlow * (exp(-2.2 * away * away) + touchWave * exp(-front * front));
}

float3 touchColor() {
    return mix(lightColor, float3(1.0), 0.3);
}
"""
