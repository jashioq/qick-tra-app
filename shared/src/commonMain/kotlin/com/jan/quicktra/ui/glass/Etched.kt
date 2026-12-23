package com.jan.quicktra.ui.glass

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.ui.Modifier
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

/** How something [etched] looks. */
@Immutable
data class EtchStyle(
    /** How soft and worn the shape is, as a share of its size. 0 is as sharp as it gets. */
    val softness: Float = 0.04f,
    /** How deep the cut looks. 0 is flat, as if only the surface was roughened. */
    val depth: Float = 0.8f,
    /** How rough and milky the floor of the cut is. 0 leaves it clear. */
    val frost: Float = 0.6f,
    /** How strongly the walls catch the light. */
    val shine: Float = 0.35f,
    /** How much of the light's color leaks out of the cut, like an edge-lit sign. */
    val glow: Float = 0.05f,
) {
    companion object {
        val Sandblasted = EtchStyle(0.035f, depth = 0.4f, frost = 0.9f, shine = 0.3f, glow = 0f)
        val Engraved = EtchStyle()
        val Carved = EtchStyle(0.045f, depth = 1.5f, frost = 0.35f, shine = 0.6f, glow = 0f)
        val EdgeLit = EtchStyle(0.04f, depth = 0.6f, frost = 0.4f, shine = 0.4f, glow = 0.6f)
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
    this then EtchedElement(key, scale, style)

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
            // Room for the soft outline, which reaches outside the letters.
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

private val PLATE_STYLE = GlassPlateStyle()

private class EtchedNode(
    var key: Any?,
    var scale: Dp,
    var style: EtchStyle,
) : SceneDrawNode(ETCH_SHADER) {

    private var maskSize = Size.Unspecified

    override val showsContent get() = false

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
        // It can't see the plate it is on, so it goes by the defaults.
        shader.setUniform("minBrightening", PLATE_STYLE.minBrightening)
        shader.setUniform("maxBrightening", PLATE_STYLE.maxBrightening)
    }
}
