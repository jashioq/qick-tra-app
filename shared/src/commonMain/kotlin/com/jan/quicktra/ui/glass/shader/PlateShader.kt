package com.jan.quicktra.ui.glass.shader

/**
 * A plate of clear, polished glass on the frosted sheet: a flat face with a rounded edge around it.
 * Shows the sheet through the glass, and the light reflected on it.
 *
 * Polished glass doesn't blur what it reflects. So every reflection here has an outline of its own,
 * and only the edge it lies on makes it narrow, bends it and lets it run out.
 */
internal const val PLATE_SHADER = SCENE_SOURCE + """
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
uniform float cornerRadius;
uniform float edgeWidth;
uniform float onePoint;
uniform float shine;
uniform float minBrightening;
uniform float maxBrightening;
uniform float minReflection;

// Bends light like window glass: 1 / 1.5.
const float REFRACTION = 0.667;

// A streak of light on the rounded edge, 0 to 1. The edge mirrors the light where it leans by
// `target`. `facing` is 1 where it is turned right to the light, and the streak tapers off from
// there, thinner and dimmer. `pixel` is how much the lean changes within a pixel, which keeps the outline smooth.
float streak(float lean, float target, float facing, float width, float pixel) {
    float taper = smoothstep(0.45, 1.0, facing);
    float reach = width * (0.25 + 0.75 * taper);
    float soft = max(pixel, reach * 0.45);
    float line = 1.0 - smoothstep(reach - soft, reach + soft, abs(lean - target));
    return line * taper * (0.35 + 0.65 * taper);
}

// The same without a side it faces: a line all around the edge.
float around(float lean, float target, float width, float pixel) {
    float soft = max(pixel, width * 0.6);
    return 1.0 - smoothstep(width - soft, width + soft, abs(lean - target));
}

// Distance to the outline of a rounded box, negative inside, and in yz the direction outwards. That
// is 0 on the face, where no edge is nearest.
float3 box(float2 p, float2 halfSize) {
    float2 fromCorner = abs(p) - (halfSize - cornerRadius);
    float2 beyond = max(fromCorner, 0.0);
    float beyondLength = length(beyond);
    float d = beyondLength + min(max(fromCorner.x, fromCorner.y), 0.0) - cornerRadius;
    return float3(d, beyondLength > 0.001 ? sign(p) * beyond / beyondLength : float2(0.0));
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
    if (coverage <= 0.0) {
        return half4(0.0);
    }

    // --- Light on the plate ---
    float share = clamp(0.5 + 0.5 * (a.x - b.x) / max(blend, 0.001), 0.0, 1.0);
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
        float3 face = hazy(sheet(coord), coord) * (1.0 + brightening) + dither(coord);
        return half4(float4(clamp(face, 0.0, 1.0), 1.0));
    }

    // Directions outwards: of an oval filling the plate, and of the nearest edge.
    float2 oval = normalize(p / (halfSize * halfSize) + float2(0.0, 0.000001));
    float outwardsLength = length(outwards);
    float2 side = outwardsLength > 0.001 ? outwards / outwardsLength : oval;
    // Reflections turn more gradually than the outline, so that they run on into the round corners.
    float2 turning = normalize(mix(side, oval, 0.6));

    // The edge is a superellipse: flat for long, then rolling over quickly at the outline. It has
    // no crease where it meets the face.
    float rim = 1.0 - clamp(-d / edgeWidth, 0.0, 1.0);
    float rim4 = rim * rim * rim * rim;
    float steep = rim * rim * rim / pow(max(1.0 - rim4, 0.0005), 0.75);
    // The sine of the angle it leans by: 0 on the face, 1 at the outline.
    float lean = steep / sqrt(1.0 + steep * steep);
    float upright = 1.0 / sqrt(1.0 + steep * steep);
    // How much of that changes within a pixel.
    float next = clamp(rim + 1.0 / edgeWidth, 0.0, 1.0);
    float next4 = next * next * next * next;
    float nextSteep = next * next * next / pow(max(1.0 - next4, 0.0005), 0.75);
    float pixel = abs(nextSteep / sqrt(1.0 + nextSteep * nextSteep) - lean) + 0.004;

    // --- What shows through the glass ---
    // The way light bends as it enters the edge, and how far that moves what is behind it.
    float inside = sqrt(1.0 - REFRACTION * REFRACTION * lean * lean);
    float bent = lean * (inside - REFRACTION * upright);
    float height = pow(max(1.0 - rim4, 0.0), 0.25);
    float2 seen = coord - side * bent * height * edgeWidth * 2.5;
    // The face is polished. Only the steepest part of the edge still shows some grain.
    float3 color = frosted(sheet(seen), coord, 0.5 * smoothstep(0.7, 1.0, lean));
    color *= 1.0 + brightening;

    // The edge looks sideways into the sheet: towards the light it gathers it, away from it not.
    float gathers = dot(turning, across);
    color *= 1.0 + bent * (gathers * 0.7 - 0.2);

    // --- Reflections ---
    float3 toSource = normalize(float3(light - coord, lightDepth * 0.5));
    float sourceSide = length(toSource.xy);
    // The lean that mirrors the light straight to the eye. Never on the face, which stays clear.
    float target = clamp(sourceSide / sqrt(2.0 + 2.0 * toSource.z), 0.42, 0.72);
    float facing = dot(turning, toSource.xy) / max(sourceSide, 0.3);
    // With the light right behind, the whole edge gathers it, as a ring.
    float behind = 1.0 - smoothstep(0.0, 0.6, sideways);

    // The light itself. Each color is bent a little differently, which tints the outline.
    float3 key = float3(
        streak(lean, target - 0.015, facing, 0.11, pixel),
        streak(lean, target, facing, 0.11, pixel),
        streak(lean, target + 0.02, facing, 0.11, pixel)
    );
    // Light that crossed the glass and bounces off the inside of the opposite edge.
    float inner = streak(lean, 0.6, -facing, 0.07, pixel);
    float ring = around(lean, 0.62, 0.2, pixel) * behind;
    // A faint glow around the light, as in any real lens.
    float bloom = pow(max(facing, 0.0), 5.0) * lean * exp(-5.0 * abs(lean - target));

    // Glass mirrors more where you see it edge on, which draws a hairline along the outline.
    float line = clamp(1.0 - abs(-d - 0.6 * onePoint) / (0.6 * onePoint), 0.0, 1.0);
    float hairline = line * (0.3 + 0.7 * smoothstep(-0.4, 1.0, facing));

    // Reflections rise and fall with the light, but bright ones are nearly white.
    float strength = clamp(brightness, 0.0, 1.0)
        * mix(minReflection * exp(-1.2 * away * away), 1.0, reached) * shine;
    float3 pale = mix(lightColor, float3(1.0), 0.65);
    float3 soft = mix(lightColor, float3(1.0), 0.25);
    color += pale * key * 0.85 * strength;
    color += soft * (inner * 0.14 + ring * 0.14 + bloom * 0.3 + hairline * 0.2) * strength;

    // --- Outline ---
    color += dither(coord);
    return half4(float4(clamp(color, 0.0, 1.0), 1.0) * coverage);
}
"""
