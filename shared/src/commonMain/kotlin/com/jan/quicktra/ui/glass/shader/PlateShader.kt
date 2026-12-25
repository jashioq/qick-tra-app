package com.jan.quicktra.ui.glass.shader

/**
 * A plate of clear, polished glass on the frosted sheet: a flat face with a rounded edge around it.
 * Shows the sheet through the glass, and the light reflected on it.
 *
 * Polished glass doesn't blur what it reflects. So every reflection here has an outline of its own,
 * and only the edge it lies on makes it narrow, bends it and lets it run out.
 */
internal const val PLATE_SHADER = SCENE_SOURCE + EDGE_SOURCE + TOUCH_SOURCE + """
// The outline is that of two shapes, which are the same for an ordinary plate.
uniform float2 centerA;
uniform float2 halfSizeA;
uniform float2 centerB;
uniform float2 halfSizeB;
// How far apart the two still flow into each other. 0 keeps them separate.
uniform float bridge;
// The plate that each shape reflects light as, and how gradually one passes into the other.
uniform float2 plateCenterA;
uniform float2 plateHalfSizeA;
uniform float2 plateCenterB;
uniform float2 plateHalfSizeB;
uniform float blend;
uniform float minBrightening;
uniform float maxBrightening;
// 1 if only the second shape is touched.
uniform float touchesSecond;
// How far light strays from a touched plate.
uniform float touchSpill;

// The glass fills with light from inside.
float3 litUp(float3 color, float pressed) {
    return color + (1.0 - clamp(color, 0.0, 1.0)) * touchColor() * pressed * 0.5;
}

half4 main(float2 coord) {
    // --- Shape ---
    float3 a = box(coord - centerA, halfSizeA);
    float3 b = box(coord - centerB, halfSizeB);
    // A smooth union: near both shapes, the outline swells into a neck between them.
    float reachAcross = max(bridge, 0.001);
    float near = max(reachAcross - abs(a.x - b.x), 0.0) / reachAcross;
    // Distance to the outline, negative inside.
    float d = min(a.x, b.x) - near * near * reachAcross * 0.25;
    float2 outwards = mix(a.yz, b.yz, a.x < b.x ? 0.5 * near : 1.0 - 0.5 * near);
    // Nothing outside the plate is painted.
    float coverage = clamp(0.5 - d, 0.0, 1.0);
    float share = clamp(0.5 + 0.5 * (a.x - b.x) / max(blend, 0.001), 0.0, 1.0);

    // --- Light from a touch ---
    float pressed = touched(coord) * mix(1.0, share, touchesSecond);
    float closeness = clamp(1.0 - d / touchSpill, 0.0, 1.0);
    // Some of it strays onto the sheet around the plate.
    float3 stray = touchColor() * min(pressed, 1.0) * closeness * closeness * 0.2 * (1.0 - coverage);
    if (coverage <= 0.0) {
        return half4(float4(stray, max(stray.r, max(stray.g, stray.b))));
    }

    // --- Light on the plate ---
    float2 center = mix(plateCenterA, plateCenterB, share);
    float2 halfSize = mix(plateHalfSizeA, plateHalfSizeB, share);
    float2 p = coord - center;
    float2 toLight = light - center;
    // Length 0 with the light right behind the plate, near 1 with the light far to one side.
    float2 across = toLight / sqrt(dot(toLight, toLight) + lightDepth * lightDepth);
    float sideways = length(across);
    float away = length(toLight) / lightRadius;
    // 1 with the light right behind the plate at normal brightness, near 0 far away.
    float reached = clamp(brightness, 0.0, 1.0) * exp(-4.5 * away * away);
    float brightening = mix(minBrightening, maxBrightening, reached);

    // The flat face, which is most of a plate. Everything below only concerns the edge and comes
    // to the same there, but is a lot more to compute.
    if (-d >= max(edgeWidth, 1.2 * onePoint)) {
        float3 face = litUp(hazy(sheet(coord), coord) * (1.0 + brightening), pressed) + dither(coord);
        return half4(float4(clamp(face, 0.0, 1.0), 1.0));
    }

    // Directions outwards: of an oval filling the plate, and of the nearest edge.
    float2 oval = normalize(p / (halfSize * halfSize) + float2(0.0, 0.000001));
    float outwardsLength = length(outwards);
    float2 side = outwardsLength > 0.001 ? outwards / outwardsLength : oval;
    // Reflections turn more gradually than the outline, so that they run on into the round corners.
    float2 turning = normalize(mix(side, oval, 0.6));

    Edge edge = edgeAt(d);

    // --- What shows through the glass ---
    float2 seen = coord - side * edge.bent * edge.height * edgeWidth * 2.5;
    // The face is polished. Only the steepest part of the edge still shows some grain.
    float3 color = frosted(sheet(seen), coord, 0.5 * smoothstep(0.7, 1.0, edge.lean));
    color *= 1.0 + brightening;

    // The edge looks sideways into the sheet: towards the light it gathers it, away from it not.
    float gathers = dot(turning, across);
    color *= 1.0 + edge.bent * (gathers * 0.7 - 0.2);

    // --- Reflections ---
    // They rise and fall with the light.
    float strength = clamp(brightness, 0.0, 1.0)
        * mix(minReflection * exp(-1.2 * away * away), 1.0, reached) * shine
        * (1.0 + nearness * NEAR_SHINE);
    color += reflections(coord, d, edge, turning, sideways) * strength;

    // Light that runs along inside the glass gets out where it is bent.
    color = litUp(color, pressed) + touchColor() * edge.bent * pressed * 0.55;

    // --- Outline ---
    color += dither(coord);
    return half4(float4(clamp(color, 0.0, 1.0), 1.0) * coverage
        + float4(stray, max(stray.r, max(stray.g, stray.b))));
}
"""
