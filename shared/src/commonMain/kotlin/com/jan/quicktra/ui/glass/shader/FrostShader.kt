package com.jan.quicktra.ui.glass.shader

/** The frosted sheet on its own. */
internal const val FROST_SHADER = SCENE_SOURCE + """
half4 main(float2 coord) {
    float3 color = frosted(sheet(coord), coord, 1.0) + dither(coord);
    return half4(float4(clamp(color, 0.0, 1.0), 1.0));
}
"""
