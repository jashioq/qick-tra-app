package com.jan.quicktra.ui.glass.shader

/**
 * The rounded edge of polished glass and the light it reflects. Follows [SCENE_SOURCE] in the shaders
 * of everything that has such an edge.
 */
internal const val EDGE_SOURCE = """
uniform float cornerRadius;
uniform float edgeWidth;
uniform float onePoint;
uniform float shine;
uniform float minReflection;

// How much stronger reflections get on something that has come close to the light.
const float NEAR_SHINE = 0.8;

// Bends light like window glass: 1 / 1.5.
const float REFRACTION = 0.667;

// A streak of light on the rounded edge, 0 to 1. The edge mirrors the light where it leans by
// `target`. `facing` is 1 where it is turned right to the light, and the streak tapers off from
// there, thinner and dimmer. `pixel` is how much the lean changes within a pixel, which keeps the
// outline smooth.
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

struct Edge {
    // The sine of the angle it leans by: 0 on the face, 1 at the outline.
    float lean;
    // How much of that changes within a pixel.
    float pixel;
    // How far light turns as it enters, and the height it falls from. Together, how far what is
    // behind the edge seems to move.
    float bent;
    float height;
};

// The edge is a superellipse: flat for long, then rolling over quickly at the outline. It has no
// crease where it meets the face. `d` is the distance to the outline, negative inside.
Edge edgeAt(float d) {
    float rim = 1.0 - clamp(-d / edgeWidth, 0.0, 1.0);
    float rim4 = rim * rim * rim * rim;
    float steep = rim * rim * rim / pow(max(1.0 - rim4, 0.0005), 0.75);
    float lean = steep / sqrt(1.0 + steep * steep);
    float upright = 1.0 / sqrt(1.0 + steep * steep);
    // The same a pixel further out.
    float next = clamp(rim + 1.0 / edgeWidth, 0.0, 1.0);
    float next4 = next * next * next * next;
    float nextSteep = next * next * next / pow(max(1.0 - next4, 0.0005), 0.75);
    float pixel = abs(nextSteep / sqrt(1.0 + nextSteep * nextSteep) - lean) + 0.004;
    float inside = sqrt(1.0 - REFRACTION * REFRACTION * lean * lean);

    Edge edge;
    edge.lean = lean;
    edge.pixel = pixel;
    edge.bent = lean * (inside - REFRACTION * upright);
    edge.height = pow(max(1.0 - rim4, 0.0), 0.25);
    return edge;
}

// All light that is reflected on the edge, to be added to what shows through it. `turning` points
// outwards, `sideways` is 0 with the light right behind the glass and near 1 far to one side.
float3 reflections(float2 coord, float d, Edge edge, float2 turning, float sideways) {
    float3 toSource = normalize(float3(light - coord, lightDepth * 0.5));
    float sourceSide = length(toSource.xy);
    // The lean that mirrors the light straight to the eye. Never on the face, which stays clear.
    float target = clamp(sourceSide / sqrt(2.0 + 2.0 * toSource.z), 0.42, 0.72);
    float facing = dot(turning, toSource.xy) / max(sourceSide, 0.3);
    // With the light right behind, the whole edge gathers it, as a ring.
    float behind = 1.0 - smoothstep(0.0, 0.6, sideways);

    // The light itself. Each color is bent a little differently, which tints the outline.
    float3 key = float3(
        streak(edge.lean, target - 0.015, facing, 0.11, edge.pixel),
        streak(edge.lean, target, facing, 0.11, edge.pixel),
        streak(edge.lean, target + 0.02, facing, 0.11, edge.pixel)
    );
    // Light that crossed the glass and bounces off the inside of the opposite edge.
    float inner = streak(edge.lean, 0.6, -facing, 0.07, edge.pixel);
    float ring = around(edge.lean, 0.62, 0.2, edge.pixel) * behind;
    // A faint glow around the light, as in any real lens.
    float bloom = pow(max(facing, 0.0), 5.0) * edge.lean * exp(-5.0 * abs(edge.lean - target));

    // Glass mirrors more where you see it edge on, which draws a hairline along the outline.
    float line = clamp(1.0 - abs(-d - 0.6 * onePoint) / (0.6 * onePoint), 0.0, 1.0);
    float hairline = line * (0.3 + 0.7 * smoothstep(-0.4, 1.0, facing));

    // Bright reflections are nearly white.
    float3 pale = mix(lightColor, float3(1.0), 0.65);
    float3 soft = mix(lightColor, float3(1.0), 0.25);
    return pale * key * 0.85
        + soft * (inner * 0.14 + ring * 0.14 + bloom * 0.3 + hairline * 0.2);
}
"""
