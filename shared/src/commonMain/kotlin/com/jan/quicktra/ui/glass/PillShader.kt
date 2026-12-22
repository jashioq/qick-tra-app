package com.jan.quicktra.ui.glass

// A pill of clear glass lying on the frosted sheet: what you see through it, and the reflections on
// it. Coordinates are those of the frosted sheet.
internal const val PILL_SHADER_SOURCE = """
uniform float2 light;
uniform float3 lightColor;
uniform float brightness;
uniform float reach;
uniform float3 sheetColor;
uniform float grainSize;
uniform float grainStrength;

uniform float2 center;
uniform float2 halfSize;
uniform float bevel;
uniform float depth;
uniform float refraction;
uniform float gloss;
uniform float farReflection;
uniform float band;
uniform float faceLightMin;
uniform float faceTint;
uniform float faceGrain;
uniform float faceLightMax;
uniform float brightest;
uniform float faceGlow;
uniform float faceGlowSpread;
uniform float outerSoftness;
uniform float reflectionFade;
""" + GRAIN_NOISE_SOURCE + """
// The frosted sheet under the button. Must match drawGlow and the frost shader.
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
// haze it adds up to, so that a smooth patch is as bright as a grainy one.
float3 frosted(float3 color, float2 point, float speckled) {
    float distance = length(point - light) / reach;
    float speckle = grain(point / grainSize);
    float visibility = grainStrength * (0.25 + brightness * exp(-4.0 * distance * distance));
    float3 grainy = mix(color, float3(speckle > 0.0 ? 1.0 : 0.0), abs(speckle) * visibility * 2.0);
    float3 hazy = mix(color, float3(0.5), 0.15 * visibility * 2.0);
    return mix(hazy, grainy, speckled);
}

// Distance to the edge of the pill, negative inside.
float pill(float2 p) {
    float2 q = float2(max(abs(p.x) - (halfSize.x - halfSize.y), 0.0), p.y);
    return length(q) - halfSize.y;
}

// Direction from the middle line of the pill towards its nearest edge.
float2 outward(float2 p) {
    float2 q = float2(sign(p.x) * max(abs(p.x) - (halfSize.x - halfSize.y), 0.0), p.y);
    float size = length(q);
    return size > 0.001 ? q / size : float2(0.0, 1.0);
}

half4 main(float2 coord) {
    float2 p = coord - center;
    float d = pill(p);
    float2 side = outward(p);

    float2 toLight = light - center;
    // Length 0 with the light right behind the button, near 1 with the light far to one side.
    float2 lean = toLight / sqrt(dot(toLight, toLight) + depth * depth);
    float away = length(toLight) / reach;
    float strength = sqrt(brightness) * exp(-1.5 * away * away);
    // Reflections have the hue and saturation the light shows on the sheet, only brighter.
    float3 seen = mix(sheetColor, mix(lightColor, float3(1.0), 0.25), 0.9 * clamp(brightness, 0.01, 1.0));
    float3 tone = seen / max(seen.r, max(seen.g, seen.b));
    float facing = dot(side, lean);

    // Nothing outside the pill is painted.
    float coverage = clamp(0.5 - d, 0.0, 1.0);
    if (coverage <= 0.0) {
        return half4(0.0);
    }

    // The surface: flat on top, rounding down to the sheet over the width of the bevel.
    // Eased at both ends, so no outline shows where the curve meets the flat top.
    float inward = clamp(-d / bevel, 0.0, 1.0);
    float slope = 1.0 - inward * inward * (3.0 - 2.0 * inward);
    float2 tilt = side * slope + p / halfSize * 0.07;
    tilt *= min(1.0, 0.98 / max(length(tilt), 0.001));
    float3 normal = float3(tilt, sqrt(1.0 - dot(tilt, tilt)));

    // Refraction: the curve bends what is behind it.
    float2 bend = -side * slope * slope * slope * bevel * refraction;
    // The face has its own amount of grain, turning into the sheet's across the bezel.
    float speckled = mix(faceGrain, 1.0, smoothstep(0.4, 0.9, slope));
    float3 color = frosted(sheet(center + p * (1.0 - 0.07 * slope) + bend), coord, speckled);

    // How the face is painted, easing into the bezel's own lift towards the edge.
    float face = 1.0 - slope;
    // How much the light reaches the face: 1 right behind it and at full brightness, near 0 far away.
    float reached = clamp(brightness / max(brightest, 0.01), 0.0, 1.0) * exp(-4.5 * away * away);
    // What is behind each point of the face, brightened: by faceLightMin with no light on it, and by
    // faceLightMax with the light right behind.
    float lift = mix(faceLightMin, faceLightMax, reached);
    color *= 1.0 + mix(0.08, lift, face);
    color = mix(color, tone, clamp(faceTint * strength * face, 0.0, 1.0));

    // Only the curved bezel is brighter on the side facing the light and dimmer on the far one.
    // With the light right behind, lean is zero and all sides look the same.
    float sideways = length(lean);
    float2 axis = sideways > 0.001 ? lean / sideways : float2(0.0, 1.0);
    float along = dot(p, axis) / dot(halfSize, abs(axis));
    float facingEnd = smoothstep(-1.0, 1.0, along);
    float curve = smoothstep(0.0, 0.5, slope);
    color *= 1.0 - 0.35 * band * sideways * (1.0 - facingEnd) * curve;
    color = mix(color, tone, clamp(0.3 * band * sideways * strength * facingEnd * facingEnd * curve, 0.0, 1.0));

    // Reflection of the light on the curved surface: a soft streak with a brighter core.
    float3 source = normalize(float3(light - coord, depth * 0.5));
    float3 halfway = normalize(source + float3(0.0, 0.0, 1.0));
    float curved = smoothstep(0.08, 0.45, length(tilt));
    // Reflections turn more gradually than the pill does, so that they run on into the round ends.
    float2 oval = normalize(p / (halfSize * halfSize) + float2(0.0, 0.000001));
    float2 turning = normalize(mix(side, oval, 0.6));
    float2 turned = turning * slope + p / halfSize * 0.07;
    turned *= min(1.0, 0.98 / max(length(turned), 0.001));
    float3 mirror = float3(turned, sqrt(1.0 - dot(turned, turned)));
    float aligned = max(dot(mirror, halfway), 0.0);
    float reflection = (pow(aligned, 60.0) * 0.55 + pow(aligned, 9.0) * 0.2) * curved;
    // Light that crossed the glass and bounces off the inside of the opposite curve.
    float inner = pow(max(dot(mirror, float3(-halfway.xy, halfway.z)), 0.0), 12.0) * curved;
    // Glass mirrors more where you see it edge on.
    float edgeOn = pow(1.0 - normal.z, 2.0);

    float fromFace = d + bevel;
    float fade = 1.0 - clamp(fromFace / faceGlowSpread, 0.0, 1.0);
    float around = fade * fade * clamp(fromFace + 0.5, 0.0, 1.0);

    float reflected = reflection * 1.3 * gloss
        + inner * 0.35 * gloss
        + edgeOn * (0.06 + 0.25 * max(facing, 0.0)) * gloss
        // With the light right behind, the whole curve gathers it.
        + slope * slope * (1.0 - length(lean)) * 0.2;
    // Weaker on the side turned away from the light. With the light right behind, lean is zero and
    // no side is turned away.
    float turnedAway = 1.0 - smoothstep(-0.3, 0.0, dot(turning, lean));
    float farSide = reflected * turnedAway * farReflection;
    reflected *= 1.0 - turnedAway;
    // Dimmed the closer it gets to the outer edge, down to nothing on the edge itself.
    float kept = reflectionFade > 0.0 ? smoothstep(0.0, reflectionFade, -d) : 1.0;
    // A glow round the face, sharp against it and fading outwards, to crisp up its edge.
    float lit = reflected * kept + around * faceGlow * (1.0 + 0.4 * facing);
    // Blending towards the tone, not adding to it, so the hue cannot drift.
    color = mix(color, tone, clamp(lit * strength, 0.0, 1.0));

    // The outer edge eases into the sheet instead of ending in a line.
    float solid = smoothstep(0.0, max(outerSoftness, 0.5), -d);
    float opacity = coverage * solid;

    // From where reflections fall inwards to the face, the button never gets darker than the face
    // would be here. It reaches equally far all round, so it has no shape of its own.
    float3 under = frosted(sheet(coord), coord, speckled);
    float3 asFace = under * (1.0 + lift);
    asFace = mix(asFace, tone, clamp(faceTint * strength, 0.0, 1.0));
    float inwards = 1.0 - smoothstep(0.4, 0.9, slope);
    // Made up for where the button is see-through, so that it still holds over the sheet.
    float3 least = under + (asFace - under) / max(solid, 0.75);
    color = mix(color, max(color, least), inwards);
    // The far side goes on after that limit, which would otherwise swallow anything this faint.
    color = mix(color, tone, clamp(farSide * kept * strength, 0.0, 1.0));
    // Without grain a slow gradient shows as bands. Less than one color step of noise hides them.
    color += (random(coord) - 0.5) / 255.0 * (1.0 - speckled);
    return half4(float4(clamp(color, 0.0, 1.0), 1.0) * opacity);
}
"""
