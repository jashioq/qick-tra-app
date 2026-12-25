package com.jan.quicktra.ui.glass

import androidx.compose.runtime.Immutable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.geometry.lerp
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.node.ModifierNodeElement
import androidx.compose.ui.node.invalidateDraw
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.jan.quicktra.ui.glass.shader.PLATE_SHADER
import com.jan.quicktra.ui.glass.shader.PlatformShader
import kotlin.math.PI
import kotlin.math.sin

/** How a [glassPlate] looks. Change the defaults here to restyle all of them. */
@Immutable
data class GlassPlateStyle(
    /** Width of the rounded edge. Wider looks more like a drop. Never more than the corner radius. */
    val edgeWidth: Dp = 24.dp,
    /** How strong the reflections on the edge are. 0 turns them off. */
    val shine: Float = 1f,
    /** How much brighter the face is than the sheet with no light on it. 0.1 is 10% brighter. */
    val minBrightening: Float = 1f,
    /** The same, with the light right behind it. */
    val maxBrightening: Float = 1.2f,
    /** How strong the reflections are with no light on the plate, 1 being right behind it. */
    val minReflection: Float = 1f,
)

/**
 * Makes the component a raised, smooth plate of glass that reflects the light of the [GlassScene].
 * It only draws behind the content: size, clicks and padding are up to the component.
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

    override fun DrawScope.bleed() = spillOf(press)

    override fun DrawScope.setUniforms(shader: PlatformShader, topLeft: Offset) {
        shader.setPress(press)
        val radius = minOf(cornerRadius.toPx(), size.minDimension / 2f)
        // An edge wider than the corners would crease where two sides meet.
        val edgeWidth = minOf(style.edgeWidth.toPx(), radius).coerceAtLeast(1f)

        val whole = Rect(topLeft, size)
        shader.setPlate("A", outline = whole, plate = whole)
        shader.setPlate("B", outline = whole, plate = whole)
        shader.setUniform("bridge", 0f)
        shader.setUniform("blend", 0f)
        shader.setUniform("touchesSecond", 0f)
        setLook(shader, radius, edgeWidth, style)
    }
}

/**
 * Two plates next to each other, a pill and at its end a circle, that melt into a single pill. Like
 * [glassPlate] it only draws, and nothing in it is laid out again while they melt.
 *
 * @param gap between the two while they are apart.
 * @param melt 0 is two plates, 1 is one. Only read while drawing.
 * @param press of the circle, if it can be clicked.
 */
fun Modifier.meltingPlates(
    gap: Dp,
    melt: () -> Float,
    style: GlassPlateStyle = GlassPlateStyle(),
    press: GlassPress? = null,
): Modifier = this then MeltingPlatesElement(gap, melt, style, press)

private data class MeltingPlatesElement(
    val gap: Dp,
    val melt: () -> Float,
    val style: GlassPlateStyle,
    val press: GlassPress?,
) : ModifierNodeElement<MeltingPlatesNode>() {
    override fun create() = MeltingPlatesNode(gap, melt, style, press)

    override fun update(node: MeltingPlatesNode) {
        node.gap = gap
        node.melt = melt
        node.style = style
        node.press = press
        node.invalidateDraw()
    }
}

// How far the two reach out for each other halfway, as a share of their height.
private const val MELT_BRIDGE = 0.8f

private class MeltingPlatesNode(
    var gap: Dp,
    var melt: () -> Float,
    var style: GlassPlateStyle,
    override var press: GlassPress?,
) : SceneDrawNode(PLATE_SHADER) {

    override fun DrawScope.bleed() = spillOf(press)

    override fun DrawScope.setUniforms(shader: PlatformShader, topLeft: Offset) {
        shader.setPress(press)
        shader.setUniform("touchesSecond", 1f)
        val melt = melt()
        val height = size.height
        val radius = height / 2f
        val whole = Rect(topLeft, size)
        val place = Rect(Offset(whole.right - height, whole.top), Size(height, height))
        val pill = whole.copy(right = place.left - gap.toPx())
        // Only the circle sinks in, and not any more once it is part of the pill.
        val sunk = (1f - (press?.scale(this) ?: 1f)) * (1f - melt) * height / 2f
        val circle = place.deflate(sunk)
        // They end up overlapping by a full circle, which leaves no notch between them.
        val growth = melt * (gap.toPx() + height) / 2f

        shader.setPlate(
            name = "A",
            outline = pill.copy(right = pill.right + growth),
            plate = lerp(pill, whole, melt),
        )
        shader.setPlate(
            name = "B",
            outline = circle.copy(left = circle.left - growth),
            plate = lerp(circle, whole, melt),
        )
        shader.setUniform("bridge", sin(PI.toFloat() * melt) * height * MELT_BRIDGE)
        shader.setUniform("blend", melt * height)
        setLook(shader, radius, minOf(style.edgeWidth.toPx(), radius).coerceAtLeast(1f), style)
    }
}

private fun PlatformShader.setPlate(name: String, outline: Rect, plate: Rect) {
    setUniform("center$name", outline.center.x, outline.center.y)
    setUniform("halfSize$name", outline.width / 2f, outline.height / 2f)
    setUniform("plateCenter$name", plate.center.x, plate.center.y)
    setUniform("plateHalfSize$name", plate.width / 2f, plate.height / 2f)
}

/** Nothing is drawn around a plate unless there is light from it. */
private fun DrawScope.spillOf(press: GlassPress?) =
    if (press != null && press.glow > 0f) PRESS_SPILL.toPx() else 0f

private fun DrawScope.setLook(
    shader: PlatformShader,
    cornerRadius: Float,
    edgeWidth: Float,
    style: GlassPlateStyle,
) {
    shader.setUniform("touchSpill", PRESS_SPILL.toPx())
    shader.setUniform("cornerRadius", cornerRadius)
    shader.setUniform("edgeWidth", edgeWidth)
    shader.setUniform("onePoint", density)
    shader.setUniform("shine", style.shine)
    shader.setUniform("minBrightening", style.minBrightening)
    shader.setUniform("maxBrightening", style.maxBrightening)
    shader.setUniform("minReflection", style.minReflection)
}
