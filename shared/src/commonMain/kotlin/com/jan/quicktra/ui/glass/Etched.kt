package com.jan.quicktra.ui.glass

import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Canvas
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.drawscope.ContentDrawScope
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.node.DrawModifierNode
import androidx.compose.ui.node.ModifierNodeElement
import androidx.compose.ui.node.TraversableNode
import androidx.compose.ui.node.findNearestAncestor
import androidx.compose.ui.node.invalidateDraw
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.jan.quicktra.ui.glass.shader.ETCH_SHADER
import com.jan.quicktra.ui.glass.shader.PlatformShader
import kotlin.math.ceil
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch

/**
 * How something [etched] looks. Change the defaults here to restyle all of it. Everything but the
 * softness goes from 0, off, to 1 or 2.
 */
@Immutable
data class EtchStyle(
    /** How soft and worn the shape is, as a share of its size. */
    val softness: Float = 0.0118f,
    /** How deep the cut looks. */
    val depth: Float = 2f,
    /** How milky the roughened glass is. */
    val frost: Float = 0.32f,
    /** How strongly the walls catch the light. */
    val shine: Float = 0.36f,
    /** How much light strays out of the cut into the glass around it. */
    val glow: Float = 1.18f,
    /** How white the scattered light is. 0 keeps the full color of the light. */
    val pale: Float = 0.71f,
    /** Uneven frosting, imperfect outlines and tiny glints. */
    val texture: Float = 0.57f,
    /** How thick the glass behind the cut is: sets how far its shadow falls. */
    val thickness: Float = 1.15f,
    /** How much it glows in the color of the light, even with no light near it. */
    val emission: Float = 0f,
)

/**
 * Cuts the content into the glass instead of drawing it: text, an icon or a whole layout. Only its
 * alpha counts, not its color, so anything without a transparent background becomes a solid block.
 *
 * The content is drawn into a bitmap, again only when it changes and not when the light moves.
 *
 * @param scale how big the shape is, such as the font size. The softness is a share of it, and so is
 * how far the halo and the shadow reach.
 * @param live draws the content again on every frame. Needed for content that changes inside a
 * graphics layer of its own, such as a text field that scrolls: nothing outside the layer is told.
 */
fun Modifier.etched(
    scale: Dp,
    style: EtchStyle = EtchStyle(),
    live: Boolean = false,
): Modifier =
    // The layer keeps the two apart: the light redraws only what is outside it, the content only
    // what is inside.
    this then EtchedElement(scale, style) then Modifier.graphicsLayer() then EtchMaskElement(live)

private data class EtchedElement(
    val scale: Dp,
    val style: EtchStyle,
) : ModifierNodeElement<EtchedNode>() {
    override fun create() = EtchedNode(scale, style)

    override fun update(node: EtchedNode) {
        node.scale = scale
        node.style = style
        node.invalidateDraw()
    }
}

// Fewer pixels than the screen: the shape is blurred anyway, and coarse pixels blur more evenly.
private const val MASK_SCALE = 0.5f

// Wear doesn't shrink with the shape, so small ones get softer than their share.
private val SMALL_EXTRA = 12.dp

/** Draws the cut in the shape of [mask], which the [EtchMaskNode] further in keeps up to date. */
private class EtchedNode(
    var scale: Dp,
    var style: EtchStyle,
) : SceneDrawNode(ETCH_SHADER), TraversableNode {

    override val traverseKey: Any get() = EtchedNode::class

    // Empty, so nothing is cut until the content has been drawn.
    var mask by mutableStateOf(ImageBitmap(1, 1))
    private var shaderMask: ImageBitmap? = null

    override val showsContent get() = false

    // The halo and the shadow reach outside the shape, and the glow further still.
    override fun DrawScope.bleed() = scale.toPx() * if (style.emission > 0f) 0.8f else 0.3f

    override fun ContentDrawScope.prepare(shader: PlatformShader) {
        // Shows nothing, but brings the mask up to date if the content has changed.
        drawContent()
        val current = mask
        if (current !== shaderMask) shader.setImage("mask", current)
        shaderMask = current
    }

    override fun DrawScope.setUniforms(shader: PlatformShader, topLeft: Offset) {
        shader.setUniform("origin", topLeft.x, topLeft.y)
        shader.setUniform("maskScale", MASK_SCALE)
        shader.setUniform("softness", ((scale + SMALL_EXTRA).toPx() * style.softness).coerceAtLeast(0.5f))
        shader.setUniform("depth", style.depth)
        shader.setUniform("frost", style.frost)
        shader.setUniform("shine", style.shine)
        shader.setUniform("glow", style.glow)
        shader.setUniform("pale", style.pale)
        shader.setUniform("texture", style.texture)
        shader.setUniform("thickness", style.thickness)
        shader.setUniform("emission", style.emission)
        shader.setUniform("onePoint", density)
        shader.setUniform("shapeSize", scale.toPx())
    }
}

private data class EtchMaskElement(val live: Boolean) : ModifierNodeElement<EtchMaskNode>() {
    override fun create() = EtchMaskNode(live)

    override fun update(node: EtchMaskNode) {
        node.live = live
        node.redrawWhileLive()
    }
}

/** Draws the content into the mask of the [EtchedNode] around it instead of on the screen. */
private class EtchMaskNode(var live: Boolean) : Modifier.Node(), DrawModifierNode {

    private var redrawing: Job? = null

    override fun onAttach() = redrawWhileLive()

    fun redrawWhileLive() {
        redrawing?.cancel()
        if (!live) return
        redrawing = coroutineScope.launch {
            while (true) withFrameNanos { invalidateDraw() }
        }
    }

    override fun ContentDrawScope.draw() {
        val etched = findNearestAncestor(EtchedNode::class) as? EtchedNode
        if (etched == null || !etched.hasShader) return drawContent()

        val mask = ImageBitmap(
            ceil(size.width * MASK_SCALE).toInt().coerceAtLeast(1),
            ceil(size.height * MASK_SCALE).toInt().coerceAtLeast(1),
        )
        val screen = drawContext.canvas
        drawContext.canvas = Canvas(mask).apply { scale(MASK_SCALE, MASK_SCALE) }
        try {
            drawContent()
        } finally {
            drawContext.canvas = screen
        }
        etched.mask = mask
    }
}
