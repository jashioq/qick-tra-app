package com.jan.quicktra.ui.glass.shader

/**
 * A slab of slightly frosted glass above everything else, and what is around it. Works on a layer with
 * all that is under it. In the slab it blurs, lightens and bends that at the edge. Around it, it takes
 * it out of focus and draws the shadow that falls on it.
 *
 * The edge is polished. So it is the clearest part, and shows an image turned inside out, as the rim
 * of a thick lens does.
 */
internal const val SHEET_SHADER = SCENE_SOURCE + EDGE_SOURCE + """
uniform shader sharp;
uniform shader soft;
uniform shader blurred;
uniform float2 center;
uniform float2 halfSize;
// How much of its own frosting shows, and how much of what is under it.
uniform float milkiness;
// How far out of focus everything around it is, from 0 to 1.
uniform float defocus;
// How dark its shadow is, and how far that reaches.
uniform float shadow;
uniform float shadowReach;

half4 main(float2 coord) {
    float3 shape = box(coord - center, halfSize);
    float d = shape.x;
    float coverage = clamp(0.5 - d, 0.0, 1.0);
    float beyond = clamp(1.0 - d / shadowReach, 0.0, 1.0);
    // --- Around the slab ---
    float3 around = float3(0.0);
    if (coverage < 1.0) {
        around = mix(sharp.eval(coord).rgb, soft.eval(coord).rgb, defocus)
            * (1.0 - shadow * beyond * beyond * beyond);
    }
    if (coverage <= 0.0) {
        return half4(half3(around), 1.0);
    }

    // --- Light on the slab ---
    float2 p = coord - center;
    float2 toLight = light - center;
    float2 across = toLight / sqrt(dot(toLight, toLight) + lightDepth * lightDepth);
    // From the nearest point of it. It is so large that its center would say little.
    float2 toNearest = max(abs(toLight) - halfSize, 0.0);
    float away = length(toNearest) / lightRadius;
    float strength = clamp(brightness, 0.0, 1.0) * mix(minReflection, 1.0, exp(-4.5 * away * away))
        * shine * (1.0 + nearness * NEAR_SHINE);

    float2 oval = normalize(p / (halfSize * halfSize) + float2(0.0, 0.000001));
    float2 side = length(shape.yz) > 0.001 ? normalize(shape.yz) : oval;
    float2 turning = normalize(mix(side, oval, 0.35));
    Edge edge = edgeAt(d);

    // --- What shows through the glass ---
    float bend = edge.bent * edgeWidth * 1.9;
    float3 under = blurred.eval(coord - side * bend).rgb;
    // Each color is bent a little differently.
    float3 clear = float3(
        sharp.eval(coord - side * bend * 0.92).r,
        sharp.eval(coord - side * bend).g,
        sharp.eval(coord - side * bend * 1.08).b
    );
    float polished = smoothstep(0.08, 0.6, edge.lean);
    float3 color = mix(under, clear, 0.75 * polished);

    // Its own frosting scatters the light that comes through.
    float3 milk = frosted(sheet(coord - side * bend), coord, 0.7 * (1.0 - polished));
    color = mix(color, milk, milkiness * (1.0 - 0.5 * polished));
    color *= 1.2 + 0.35 * nearness;

    // The edge gathers the light on the side towards it.
    color *= 1.0 + edge.bent * (dot(turning, across) * 0.8 + 0.6);

    // --- Reflections ---
    color += reflections(coord, d, edge, turning, length(across)) * strength;

    color = clamp(color + dither(coord), 0.0, 1.0);
    return half4(float4(mix(around, color, coverage), 1.0));
}
"""
