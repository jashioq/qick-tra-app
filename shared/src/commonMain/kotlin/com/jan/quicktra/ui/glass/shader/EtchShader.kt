package com.jan.quicktra.ui.glass.shader

/**
 * A shape etched into the glass, given as the alpha of `mask`.
 *
 * It is laid over the plate as real frosting is: the roughened glass holds back part of the light
 * coming through and scatters its own share, which is paler than the light itself. So it needs to
 * know nothing about the plate, except for about how bright it is: PLATE_FACE.
 */
internal const val ETCH_SHADER = SCENE_SOURCE + """
uniform shader mask;
uniform float maskScale;
uniform float2 origin;
uniform float onePoint;
uniform float shapeSize;
uniform float softness;
uniform float depth;
uniform float frost;
uniform float shine;
uniform float glow;
uniform float pale;
uniform float texture;
uniform float thickness;
uniform float emission;

// How much brighter than the sheet the face of a plate is. It goes with the default brightening in
// GlassPlateStyle. The etching does not notice when a single plate has another one.
const float PLATE_FACE = 2.1;

float cut(float2 point) {
    return mask.eval((point - origin) * maskScale).a;
}

// Evenly spread points of a disk with radius 1.
float2 spiral(float index, float count, float turn) {
    float angle = 2.3999632 * index + turn;
    return float2(cos(angle), sin(angle)) * sqrt((index + 0.5) / count);
}

half4 main(float2 coord) {
    // Texture belongs to the glass, so it is measured from the component and moves along with it.
    float2 spot = (coord - origin) / onePoint;

    // --- Light ---
    float2 toLight = light - coord;
    float away = length(toLight) / lightRadius;
    // Length 0 with the light right behind, near 1 with the light far to one side.
    float2 across = toLight / sqrt(dot(toLight, toLight) + lightDepth * lightDepth);
    float3 through = sheet(coord);
    // How bright the plate is here.
    float level = max(through.r, max(through.g, through.b)) * PLATE_FACE;
    // Rough glass scatters mostly straight on, so it flares up where the light is right behind it.
    float flare = clamp(brightness, 0.0, 1.0) * exp(-16.0 * away * away);

    // --- Shape ---
    // No hand or acid follows an outline perfectly.
    float2 wobble = float2(noise(spot / 1.7), noise(spot / 1.7 + 37.0))
        + 0.6 * float2(noise(spot / 0.7 + 11.0), noise(spot / 0.7 + 71.0));
    float2 point = coord + wobble * texture * min(softness * 0.4, onePoint * 0.6);

    // A Gaussian blur. It gives how deep the hollow is, 0 to 1, and which way it gets deeper.
    float hollow = 0.0;
    float2 slope = float2(0.0);
    float total = 0.0;
    for (int i = 0; i < 32; i++) {
        float2 offset = spiral(float(i), 32.0, 0.0) * 2.3;
        float weight = exp(-0.5 * dot(offset, offset));
        float there = cut(point + offset * softness) * weight;
        hollow += there;
        slope += offset * there;
        total += weight;
    }
    hollow /= total;
    // About 1 halfway down a straight wall, 0 on the floor and outside.
    slope *= 2.5 / total;
    float wall = min(length(slope), 1.0);
    float body = smoothstep(0.05, 0.8, hollow);

    // Two wide, faint blurs. Turning the samples differently for each pixel makes grain of what
    // would otherwise be visible copies of the shape.
    float turn = random(coord) * 6.2831853;
    float halo = 0.0;
    float shadow = 0.0;
    // The far side of the glass is seen past the cut, pushed away from the light.
    float2 shift = across * thickness * shapeSize * 0.13;
    float shadowBlur = softness + thickness * shapeSize * 0.05;
    for (int i = 0; i < 14; i++) {
        float2 offset = spiral(float(i), 14.0, turn);
        halo += cut(coord + offset * shapeSize * 0.24) * (1.0 - 0.6 * dot(offset, offset));
        shadow += cut(coord + shift + offset * shadowBlur * 1.6);
    }
    halo /= 14.0 * 0.7;
    shadow /= 14.0;
    // What it gives off itself reaches further.
    float aura = 0.0;
    if (emission > 0.0) {
        for (int i = 0; i < 32; i++) {
            float2 offset = spiral(float(i), 32.0, turn);
            float fade = 1.0 - dot(offset, offset);
            aura += cut(coord + offset * shapeSize * 0.75) * fade * fade;
        }
        aura /= 32.0 / 3.0;
    }
    if (hollow + halo + shadow + aura <= 0.002) {
        return half4(0.0);
    }

    // --- Surface ---
    // Cloudy patches and a finer tooth: etching never bites evenly.
    float cloudy = noise(spot / 5.0) * 0.5 + noise(spot / 1.9 + 23.0) * 0.45;
    float tooth = noise(spot / 0.6 + 5.0);
    float bite = 1.0 + texture * (cloudy * 0.8 + tooth * 0.2);
    // Tiny facets. Each one flashes only while the light is in its own direction.
    float2 cell = floor(spot / 0.8);
    float2 inCell = fract(spot / 0.8) - 0.5;
    float facing = random(cell + 3.0) + dot(across, float2(random(cell + 17.0), random(cell + 29.0)) - 0.5) * 5.0;
    float sparkle = pow(0.5 + 0.5 * cos(6.2831853 * facing), 40.0)
        * smoothstep(0.5, 0.0, length(inCell)) * texture;

    // --- Layers, each as color with coverage ---
    // Only bright light washes out. Dim, it keeps its color instead of turning gray.
    float3 tone = mix(lightColor, float3(1.0), pale * mix(0.45, 1.0, smoothstep(0.0, 0.7, level)));
    float lit = smoothstep(0.0, 1.2, dot(slope, across) * depth);
    float shaded = smoothstep(0.0, 1.2, -dot(slope, across) * depth);

    // Frosting is a little denser along the outline, where the cut starts.
    float milky = clamp(body * frost * 0.85 * bite * (1.0 + 0.25 * wall), 0.0, 1.0);
    float scattered = level * (1.25 + 0.4 * flare) + 0.05;
    scattered *= 1.0 + sparkle * 0.7;
    float3 color = tone * scattered * milky;
    float coverage = milky;

    // The wall next to the light is in shade, the one across from it catches the light.
    float shade = shaded * 0.55 * body;
    color *= 1.0 - shade;
    coverage = 1.0 - (1.0 - coverage) * (1.0 - shade);
    color += mix(tone, float3(1.0), 0.4) * lit * body * shine * (level * 1.1 + 0.04);

    // Around the cut: its shadow deeper in the glass, and light that strays out of it.
    float outside = 1.0 - body;
    coverage += (1.0 - coverage) * shadow * outside * min(thickness, 1.0) * 0.45;
    color += tone * halo * glow * (level * 0.35 + 0.2 * flare) * (0.4 + 0.6 * outside);

    // Its own light doesn't depend on the light behind it. White hot in the cut, colored around it.
    float3 own = mix(lightColor, float3(1.0), 0.75) * body * 0.9
        + mix(lightColor, float3(1.0), 0.15) * aura * outside * 0.9;
    color += (1.0 - clamp(color, 0.0, 1.0)) * clamp(own * emission, 0.0, 1.0);

    color = clamp(color + dither(coord) * coverage, 0.0, 1.0);
    coverage = max(coverage, max(color.r, max(color.g, color.b)) * 0.999);
    return half4(float4(color, clamp(coverage, 0.0, 1.0)));
}
"""
