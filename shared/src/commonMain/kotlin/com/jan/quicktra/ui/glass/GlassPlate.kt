package com.jan.quicktra.ui.glass

import androidx.compose.runtime.Immutable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.node.ModifierNodeElement
import androidx.compose.ui.node.invalidateDraw
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.jan.quicktra.ui.glass.shader.PLATE_SHADER
import com.jan.quicktra.ui.glass.shader.PlatformShader
import kotlin.math.ceil

/** How a [glassPlate] looks. Change the defaults here to restyle all of them. */
@Immutable
data class GlassPlateStyle(
    /** Width of the rounded edge. Wider looks more like a drop. Never more than the corner radius. */
    val edgeWidth: Dp = 24.dp,
    /** How far in from the outline the plate fades into the sheet. 0 gives a sharp outline. */
    val edgeFade: Dp = 0.dp,
    /** How strong the reflections on the edge are. 0 turns them off. */
    val shine: Float = 1f,
    /** How dark the shadow is where the plate touches the sheet. 0 turns it off. */
    val shadow: Float = 0.45f,
    /** How far that shadow reaches around the plate. */
    val shadowSize: Dp = 14.dp,
    /** How much brighter the face is than the sheet with no light on it. 0.1 is 10% brighter. */
    val minBrightening: Float = 1f,
    /** The same, with the light right behind it. */
    val maxBrightening: Float = 1.2f,
    /** How strong the reflections are with no light on the plate, 1 being right behind it. */
    val minReflection: Float = 1f,
)

/**
 * Makes the component a raised, smooth plate of glass that reflects the light of the [GlassScene].
 * It only draws behind the content, and a shadow around it: size, clicks and padding are up to the component.
 *
 * It paints the sheet it lies on, not what is really under it, so a plate on top of another plate
 * hides that one.
 *
 * @param cornerRadius limited to half the shorter side, so the default gives a pill or a circle.
 */
fun Modifier.glassPlate(
    cornerRadius: Dp = Dp.Infinity,
    style: GlassPlateStyle = GlassPlateStyle(),
): Modifier = this then GlassPlateElement(cornerRadius, style)

private data class GlassPlateElement(
    val cornerRadius: Dp,
    val style: GlassPlateStyle,
) : ModifierNodeElement<GlassPlateNode>() {
    override fun create() = GlassPlateNode(cornerRadius, style)

    override fun update(node: GlassPlateNode) {
        node.cornerRadius = cornerRadius
        node.style = style
        node.invalidateDraw()
    }
}

private class GlassPlateNode(
    var cornerRadius: Dp,
    var style: GlassPlateStyle,
) : SceneDrawNode(PLATE_SHADER) {

    // The shadow lies around the plate.
    override fun DrawScope.bleed() = if (style.shadow > 0f) ceil(style.shadowSize.toPx()) else 0f

    override fun DrawScope.setUniforms(shader: PlatformShader, topLeft: Offset) {
        val radius = minOf(cornerRadius.toPx(), size.minDimension / 2f)
        // An edge wider than the corners would crease where two sides meet.
        val edgeWidth = minOf(style.edgeWidth.toPx(), radius).coerceAtLeast(1f)

        shader.setUniform("center", topLeft.x + size.width / 2f, topLeft.y + size.height / 2f)
        shader.setUniform("halfSize", size.width / 2f, size.height / 2f)
        shader.setUniform("cornerRadius", radius)
        shader.setUniform("edgeWidth", edgeWidth)
        shader.setUniform("edgeFade", style.edgeFade.toPx())
        shader.setUniform("onePoint", density)
        shader.setUniform("shine", style.shine)
        shader.setUniform("shadow", style.shadow)
        shader.setUniform("shadowSize", style.shadowSize.toPx())
        shader.setUniform("minBrightening", style.minBrightening)
        shader.setUniform("maxBrightening", style.maxBrightening)
        shader.setUniform("minReflection", style.minReflection)
    }
}
