package com.jan.quicktra.ui.glass.shader

/**
 * A plate of clear glass on the frosted sheet: a flat face with a rounded edge around it. Shows the
 * sheet through the glass, and the light reflected on it.
 */
internal const val PLATE_SHADER = SCENE_SOURCE + """
uniform float2 center;
uniform float2 halfSize;
uniform float cornerRadius;
uniform float edgeWidth;
uniform float edgeFade;
uniform float shine;
uniform float minBrightening;
uniform float maxBrightening;

// Reflections with no light on the plate, as a share of those with the light right behind it.
const float MIN_REFLECTION = 0.15;
// Reflections on the side turned away from the light, as a share of the rest.
const float FAR_SIDE = 0.2;

// The direction a surface faces when it leans by this much.
float3 surface(float2 tilt) {
    tilt *= min(1.0, 0.98 / max(length(tilt), 0.001));
    return float3(tilt, sqrt(1.0 - dot(tilt, tilt)));
}

half4 main(float2 coord) {
    // --- Shape ---
    float2 p = coord - center;
    float2 fromCorner = abs(p) - (halfSize - cornerRadius);
    float2 beyond = max(fromCorner, 0.0);
    float beyondLength = length(beyond);
    // Distance to the outline, negative inside.
    float d = beyondLength + min(max(fromCorner.x, fromCorner.y), 0.0) - cornerRadius;
    // Nothing outside the plate is painted.
    float coverage = clamp(0.5 - d, 0.0, 1.0);
    if (coverage <= 0.0) {
        return half4(0.0);
    }
    // Directions outwards: of an oval filling the plate, and of the nearest edge.
    float2 oval = normalize(p / (halfSize * halfSize) + float2(0.0, 0.000001));
    float2 side = beyondLength > 0.001 ? sign(p) * beyond / beyondLength : oval;

    // 1 at the outline, 0 on the flat face. Eased at both ends, so no line shows where they meet.
    float inward = clamp(-d / edgeWidth, 0.0, 1.0);
    float slope = 1.0 - inward * inward * (3.0 - 2.0 * inward);
    float face = 1.0 - slope;
    // Even the face is very slightly domed.
    float2 dome = p / halfSize * 0.07;
    float3 normal = surface(side * slope + dome);

    // --- Light on the plate ---
    float2 toLight = light - center;
    // Length 0 with the light right behind the plate, near 1 with the light far to one side.
    float2 lean = toLight / sqrt(dot(toLight, toLight) + lightDepth * lightDepth);
    float sideways = length(lean);
    float away = length(toLight) / lightRadius;
    // 1 with the light right behind the plate at normal brightness, near 0 far away.
    float reached = clamp(brightness, 0.0, 1.0) * exp(-4.5 * away * away);
    float brightening = mix(minBrightening, maxBrightening, reached);
    float strength = mix(MIN_REFLECTION, 1.0, reached);

    // --- What shows through the glass ---
    // The edge bends what is behind it. The face is smooth, the edge turns as grainy as the sheet.
    float2 bend = -side * slope * slope * slope * edgeWidth;
    float speckled = smoothstep(0.4, 0.9, slope);
    float3 color = frosted(sheet(center + p * (1.0 - 0.07 * slope) + bend), coord, speckled);
    color *= 1.0 + mix(0.08, brightening, face);

    // The edge is brighter at the end facing the light and dimmer at the other one.
    float2 axis = sideways > 0.001 ? lean / sideways : float2(0.0, 1.0);
    float along = dot(p, axis) / dot(halfSize, abs(axis));
    float facingEnd = smoothstep(-1.0, 1.0, along);
    float onEdge = smoothstep(0.0, 0.5, slope);
    color *= 1.0 - 0.35 * sideways * strength * (1.0 - facingEnd) * onEdge;
    color *= 1.0 + 0.2 * sideways * strength * facingEnd * facingEnd * onEdge;

    // --- Reflections ---
    float3 toSource = normalize(float3(light - coord, lightDepth * 0.5));
    float3 halfway = normalize(toSource + float3(0.0, 0.0, 1.0));
    float curved = smoothstep(0.08, 0.45, length(normal.xy));
    // They turn more gradually than the outline does, so that they run on into the round corners.
    float2 turning = normalize(mix(side, oval, 0.6));
    float3 mirror = surface(turning * slope + dome);
    // A soft streak with a brighter core.
    float aligned = max(dot(mirror, halfway), 0.0);
    float streak = (pow(aligned, 60.0) * 0.55 + pow(aligned, 9.0) * 0.2) * curved;
    // Light that crossed the glass and bounces off the inside of the opposite edge.
    float inner = pow(max(dot(mirror, float3(-halfway.xy, halfway.z)), 0.0), 12.0) * curved;
    // Glass mirrors more where you see it edge on.
    float edgeOn = pow(1.0 - normal.z, 2.0);
    float reflected = streak * 1.3 * shine
        + inner * 0.35 * shine
        + edgeOn * (0.06 + 0.25 * max(dot(side, lean), 0.0)) * shine
        // With the light right behind, the whole edge gathers it.
        + slope * slope * (1.0 - sideways) * 0.2;
    // With the light right behind, lean is zero and no side is turned away.
    float turnedAway = 1.0 - smoothstep(-0.3, 0.0, dot(turning, lean));
    // Both the reflections and the plate itself fade out towards the outline.
    float solid = smoothstep(0.0, max(edgeFade, 0.5), -d);
    // They brighten what is there by a share of it, so they rise and fall with the light and keep
    // its hue.
    color *= 1.0 + reflected * (1.0 - turnedAway) * solid * strength;

    // --- Where the edge falls inwards to the face ---
    // It never gets darker than the face would be here. This reaches equally far all round, so it
    // has no shape of its own.
    float3 under = frosted(sheet(coord), coord, speckled);
    // Made up for where the plate is see-through, so that it still holds over the sheet.
    float3 least = under + (under * (1.0 + brightening) - under) / max(solid, 0.75);
    color = mix(color, max(color, least), 1.0 - smoothstep(0.4, 0.9, slope));
    // The far side goes on after that limit, which would otherwise swallow anything this faint.
    color *= 1.0 + reflected * turnedAway * FAR_SIDE * solid * strength;

    color += dither(coord);
    return half4(float4(clamp(color, 0.0, 1.0), 1.0) * coverage * solid);
}
"""
