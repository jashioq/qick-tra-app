package com.jan.quicktra.ui.glass.shader

/**
 * PROTOTYPE. A shape worn into the glass, with no sharp line anywhere. The shape comes in as the
 * alpha of `mask`. It is blurred into a smooth hollow, and the light falls on the slopes of that.
 */
internal const val ETCH_SHADER = SCENE_SOURCE + """
uniform shader mask;
uniform float maskScale;
uniform float2 origin;
uniform float softness;
uniform float depth;
uniform float frost;
uniform float shine;
uniform float glow;
uniform float minBrightening;
uniform float maxBrightening;

half4 main(float2 coord) {
    // --- Shape ---
    // A Gaussian blur, sampled along a spiral. It gives how deep the hollow is here, 0 to 1, and
    // which way it gets deeper.
    float hollow = 0.0;
    float2 slope = float2(0.0);
    float total = 0.0;
    for (int i = 0; i < 40; i++) {
        float t = (float(i) + 0.5) / 40.0;
        float angle = 2.3999632 * float(i);
        // In units of softness.
        float2 offset = float2(cos(angle), sin(angle)) * 2.3 * sqrt(t);
        float weight = exp(-0.5 * dot(offset, offset));
        float there = mask.eval((coord + offset * softness - origin) * maskScale).a * weight;
        hollow += there;
        slope += offset * there;
        total += weight;
    }
    hollow /= total;
    // About 1 halfway down a straight wall, 0 on the floor and outside.
    slope *= 2.5 / total;
    if (hollow <= 0.002) {
        return half4(0.0);
    }
    float wall = min(length(slope), 1.0);
    // Thin strokes never reach the full depth, so they count as floor a little earlier.
    float body = smoothstep(0.0, 0.8, hollow);

    // --- Light ---
    float2 toLight = light - coord;
    float away = length(toLight) / lightRadius;
    float reached = clamp(brightness, 0.0, 1.0) * exp(-4.5 * away * away);
    float strength = mix(0.3, 1.0, reached);
    // Length 0 with the light right behind, near 1 with the light far to one side.
    float2 across = toLight / sqrt(dot(toLight, toLight) + lightDepth * lightDepth);
    float facing = dot(slope, across) * depth;
    float lit = smoothstep(0.0, 1.2, facing);
    float shaded = smoothstep(0.0, 1.2, -facing);

    // --- Color ---
    float3 behind = frosted(sheet(coord + slope * softness * depth * 2.0), coord, frost * 0.5);
    // As bright as the face of the plate around it.
    behind *= 1.0 + mix(minBrightening, maxBrightening, reached);
    // The rough floor scatters the light. Everything is a share of what is there, as on the plate,
    // so it keeps the light's hue.
    float3 color = behind * (1.0 + frost * mix(0.7, 1.0, reached));
    // Never quite black, which keeps it readable far from the light.
    color += mix(lightColor, float3(1.0), 0.4) * frost * 0.07;
    color += lightColor * glow * mix(0.1, 0.8, reached) * (0.4 + 0.6 * wall);
    color *= 1.0 + lit * 1.3 * shine * strength;
    color *= 1.0 - shaded * 0.7;
    // With the light right behind no side is shaded, all of the walls gather a little.
    color *= 1.0 + wall * (1.0 - length(across)) * 0.35 * shine * depth * reached;

    color += dither(coord);
    return half4(float4(clamp(color, 0.0, 1.0), 1.0) * body);
}
"""
