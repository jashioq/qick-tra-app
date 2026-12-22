package com.jan.quicktra.ui.glass

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp

private val WIDTH = 200.dp
private val HEIGHT = 64.dp

// Width of the rounded edge. Up to half the height: wider looks more like a drop of glass.
private val BEVEL = 24.dp
// How far in from the outer edge the button fades into the sheet. 0 gives a sharp edge.
private val OUTER_SOFTNESS = 12.dp
// Dims the reflections towards the outer edge, over this distance from it. 0 leaves them as they
// are; a bigger number removes more of them.
private val REFLECTION_FADE = 12.dp

// How strongly the curved bezel bends what is behind it, how strong the reflections are, and how
// much brighter the bezel is on the side facing the light. 0 turns an effect off.
private const val REFRACTION = 1f
private const val GLOSS = 0.5f
// Strength of the reflections on the side turned away from the light: 0 is off, 1 is as strong as
// the rest.
private const val FAR_REFLECTION = 0.2f
private const val BEZEL_LIGHT = 1f

// A base glow round the face that sharpens its edge: how strong it is (0 is off), and how far it
// fades towards the outer side.
private const val FACE_GLOW = 0f
private val FACE_GLOW_SPREAD = 1.dp

// How the flat face is painted over the sheet.
// Light: how much brighter the face is than what is behind it, from the least light on it to the
// most. 0.1 is 10% brighter.
private const val FACE_LIGHT_MIN = 0.1f
private const val FACE_LIGHT_MAX = 0.4f
// How strong the reflections, the bezel light and the glow are, from the least light on the button
// to the most. 0 is off, and higher is brighter. FACE_TINT follows it too.
private const val EFFECT_LIGHT_MIN = 0.15f
private const val EFFECT_LIGHT_MAX = 1f
// Tint: how much the face fills with the light's color, from 0 (none) to 1.
private const val FACE_TINT = 0f

// How much of the frost's grain shows on the face: 0 is smooth, 1 is as grainy as the sheet.
private const val FACE_GRAIN = 0f

// Pressing flattens the curve to this fraction of its width.
private const val PRESSED_BEVEL = 0.6f

// How far behind the sheet the light sits. A bigger number makes reflections turn more gently.
private val LIGHT_DEPTH = 100.dp

/** A pill of clear glass lying on the sheet, bending and reflecting the light behind it. */
@Composable
fun GlassPillButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit = {},
) {
    val lightState = LocalAmbientLight.current
    val shader = remember { createPlatformShader(PILL_SHADER_SOURCE) }
    var topLeft by remember { mutableStateOf(Offset.Zero) }
    val interactions = remember { MutableInteractionSource() }
    val pressed by interactions.collectIsPressedAsState()
    val curve by animateFloatAsState(if (pressed) PRESSED_BEVEL else 1f)

    Box(
        modifier = modifier
            .size(WIDTH, HEIGHT)
            .onGloballyPositioned { topLeft = it.boundsInRoot().topLeft }
            .clickable(
                interactionSource = interactions,
                indication = null,
                role = Role.Button,
                onClick = onClick,
            )
            .drawBehind {
                if (shader != null) drawGlassPill(shader, lightState, topLeft, curve)
            },
        contentAlignment = Alignment.Center,
        content = content,
    )
}

/** Runs [PILL_SHADER_SOURCE] over the button. */
private fun DrawScope.drawGlassPill(
    shader: PlatformShader,
    lightState: AmbientLightState,
    topLeft: Offset,
    curve: Float,
) {
    val settings = lightState.settings
    val light = lightState.light
    val source = lightState.positionInPixels

    shader.setSheetUniforms(
        lightCenter = source,
        lightColor = light.color,
        brightness = light.brightness,
        reach = settings.lightRadius.toPx(),
        grainSize = settings.grainSize.toPx(),
        grainStrength = settings.grainStrength,
    )
    shader.setUniform("center", topLeft.x + size.width / 2f, topLeft.y + size.height / 2f)
    shader.setUniform("halfSize", size.width / 2f, size.height / 2f)
    shader.setUniform("bevel", BEVEL.toPx() * curve)
    shader.setUniform("depth", LIGHT_DEPTH.toPx())
    shader.setUniform("refraction", REFRACTION)
    shader.setUniform("gloss", GLOSS)
    shader.setUniform("farReflection", FAR_REFLECTION)
    shader.setUniform("band", BEZEL_LIGHT)
    shader.setUniform("faceGlow", FACE_GLOW)
    shader.setUniform("faceGlowSpread", FACE_GLOW_SPREAD.toPx())
    shader.setUniform("faceLightMin", FACE_LIGHT_MIN)
    shader.setUniform("faceTint", FACE_TINT)
    shader.setUniform("faceGrain", FACE_GRAIN)
    shader.setUniform("faceLightMax", FACE_LIGHT_MAX)
    shader.setUniform("brightest", settings.brightness.endInclusive)
    shader.setUniform("effectLightMin", EFFECT_LIGHT_MIN)
    shader.setUniform("effectLightMax", EFFECT_LIGHT_MAX)
    shader.setUniform("outerSoftness", OUTER_SOFTNESS.toPx())
    shader.setUniform("reflectionFade", REFLECTION_FADE.toPx())

    // Shifted so that the shader works in the coordinates of the whole sheet.
    translate(-topLeft.x, -topLeft.y) {
        drawRect(brush = shader.toBrush(), topLeft = topLeft, size = size)
    }
}
