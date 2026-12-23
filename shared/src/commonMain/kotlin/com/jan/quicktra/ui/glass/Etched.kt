package com.jan.quicktra.ui.glass

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.draw.paint
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Canvas
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.drawscope.ContentDrawScope
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.rememberVectorPainter
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.node.ModifierNodeElement
import androidx.compose.ui.node.invalidateDraw
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import com.jan.quicktra.ui.glass.shader.ETCH_SHADER
import com.jan.quicktra.ui.glass.shader.PlatformShader
import kotlin.math.ceil

// PROTOTYPE: everything in this file is for trying out looks.

/** How something [etched] looks. Everything but the softness goes from 0, off, to 1 or 2. */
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
) {
    companion object {
        val Sandblasted = EtchStyle(0.022f, 0.3f, 0.95f, 0.15f, 0.4f, 0.7f, 0.7f, 0.3f)
        val Engraved = EtchStyle()
        val Carved = EtchStyle(0.04f, 1.5f, 0.2f, 0.9f, 0.3f, 0.6f, 0.2f, 1f)
        val EdgeLit = EtchStyle(0.03f, 0.6f, 0.5f, 0.7f, 1.2f, 0.25f, 0.4f, 0.4f)
    }
}

/**
 * Cuts the content into the glass instead of drawing it. Only its alpha counts, not its color.
 *
 * The content is drawn once into a bitmap and kept, so that a moving light doesn't draw it again.
 * Pass a new [key] whenever the content looks different. A new size is noticed without it.
 *
 * @param scale how big the shape is, such as the font size. The softness is a share of it.
 */
fun Modifier.etched(key: Any?, scale: Dp, style: EtchStyle = EtchStyle()): Modifier =
    drawWithContent { if (EtchLab.visible) drawContent() } then EtchedElement(key, scale, style)

@Composable
fun EtchedText(
    text: String,
    fontSize: TextUnit,
    modifier: Modifier = Modifier,
    weight: FontWeight = FontWeight.Bold,
    style: EtchStyle = EtchLab.style,
) {
    val scale = with(LocalDensity.current) { fontSize.toDp() }
    Text(
        text = text,
        modifier = modifier
            .etched(listOf(text, fontSize, weight), scale, style)
            .padding(scale * 0.12f),
        color = Color.White,
        fontSize = fontSize,
        fontWeight = weight,
        lineHeight = fontSize * 1.2f,
    )
}

@Composable
fun EtchedIcon(
    icon: ImageVector,
    size: Dp,
    modifier: Modifier = Modifier,
    style: EtchStyle = EtchLab.style,
) {
    Box(
        modifier
            .etched(icon, size, style)
            .padding(size * 0.12f)
            .size(size)
            .paint(rememberVectorPainter(icon), contentScale = ContentScale.Fit),
    )
}

private data class EtchedElement(
    val key: Any?,
    val scale: Dp,
    val style: EtchStyle,
) : ModifierNodeElement<EtchedNode>() {
    override fun create() = EtchedNode(key, scale, style)

    override fun update(node: EtchedNode) {
        if (node.key != key) node.forgetMask()
        node.key = key
        node.scale = scale
        node.style = style
        node.invalidateDraw()
    }
}

// Fewer pixels than the screen: the shape is blurred anyway, and coarse pixels blur more evenly.
private const val MASK_SCALE = 0.5f

// Wear doesn't shrink with the shape, so small ones get softer than their share.
private val SMALL_EXTRA = 12.dp

private class EtchedNode(
    var key: Any?,
    var scale: Dp,
    var style: EtchStyle,
) : SceneDrawNode(ETCH_SHADER) {

    private var maskSize = Size.Unspecified

    override val showsContent get() = false

    // The halo and the shadow reach outside the shape.
    override fun DrawScope.bleed() = scale.toPx() * 0.3f

    fun forgetMask() {
        maskSize = Size.Unspecified
    }

    override fun ContentDrawScope.prepare(shader: PlatformShader) {
        if (maskSize == size) return
        maskSize = size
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
        shader.setImage("mask", mask)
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
        shader.setUniform("onePoint", density)
        shader.setUniform("shapeSize", scale.toPx())
    }
}
