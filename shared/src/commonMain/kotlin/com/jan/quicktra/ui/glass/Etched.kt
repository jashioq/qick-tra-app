package com.jan.quicktra.ui.glass

import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Canvas
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.ImageBitmapConfig
import androidx.compose.ui.graphics.drawscope.ContentDrawScope
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.node.CompositionLocalConsumerModifierNode
import androidx.compose.ui.node.DrawModifierNode
import androidx.compose.ui.node.ModifierNodeElement
import androidx.compose.ui.node.TraversableNode
import androidx.compose.ui.node.currentValueOf
import androidx.compose.ui.node.findNearestAncestor
import androidx.compose.ui.node.invalidateDraw
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.jan.quicktra.ui.glass.shader.ETCH_SHADER
import com.jan.quicktra.ui.glass.shader.PlatformShader
import com.jan.quicktra.ui.glass.shader.blurred
import kotlin.coroutines.EmptyCoroutineContext
import kotlin.math.ceil
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** Of everything that glows. The app has only this and no glow, so that nothing outshines the rest. */
private const val GLOW = 0.3f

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
    /** Whether it glows a little in the color of the light, even with no light near it. */
    val glows: Boolean = false,
)

/**
 * Cuts the content into the glass instead of drawing it: text, an icon or a whole layout. Only its
 * alpha counts, not its color, so anything without a transparent background becomes a solid block.
 *
 * The content is drawn into a bitmap and blurred, again only when it changes and not when the light
 * moves. The blurring is done in the background, so a change shows a frame or two later.
 *
 * @param scale how big the shape is, such as the font size. The softness is a share of it, and so is
 * how far the halo and the shadow reach.
 * @param contentKey what the content shows, if it is in a graphics layer of its own, such as the text
 * of a text field. Nothing outside that layer is told when the content changes, but a new key is.
 * @param live also keeps up with changes that no key tells of, such as a blinking cursor. It takes
 * redrawing the screen a few times per second, so only use it while there can be any.
 */
fun Modifier.etched(
    scale: Dp,
    style: EtchStyle = EtchStyle(),
    contentKey: Any? = null,
    live: Boolean = false,
): Modifier =
    // The layer keeps the two apart: the light redraws only what is outside it, the content only
    // what is inside.
    this then EtchedElement(scale, style) then Modifier.graphicsLayer() then EtchMaskElement(contentKey, live)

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

// Of the wide blurs compared with the mask. They have no detail to lose, and take a quarter of the time.
private const val WIDE_SCALE = 0.5f

// In the same format as the others: the GPU would need another version of the shader for it.
private val NO_AURA = ImageBitmap(1, 1, ImageBitmapConfig.Alpha8)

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
    /** The shape as it should look now. */
    private var shape: EtchShape? = null
    /** The latest shape that has been blurred, which is the one that shows. */
    private var blurs by mutableStateOf<EtchBlurs?>(null)
    private var shownBlurs: EtchBlurs? = null
    private var blurring: Job? = null

    override val showsContent get() = false

    // The halo and the shadow reach outside the shape, and the glow further still.
    override fun DrawScope.bleed() = scale.toPx() * if (style.glows) 0.8f else 0.3f

    override fun ContentDrawScope.prepare(shader: PlatformShader): Boolean {
        // Shows nothing, but brings the mask up to date if the content has changed.
        drawContent()
        shape = EtchShape(
            mask = mask,
            margin = ceil(bleed() * MASK_SCALE).toInt() + 1,
            softness = softness() * MASK_SCALE,
            size = scale.toPx() * MASK_SCALE,
            thickness = style.thickness,
            hasAura = style.glows,
        )
        keepBlurring()
        val current = blurs ?: return false
        if (current !== shownBlurs) current.setImages(shader)
        shownBlurs = current
        return true
    }

    /**
     * Blurs the [shape] unless that is done. It takes longer than a frame may, right when a screen
     * opens, so not on the main thread. While it is busy, only the latest shape waits.
     */
    private fun keepBlurring() {
        if (blurring?.isActive == true || shape == blurs?.shape) return
        val context = if (currentValueOf(LocalEtchesAtOnce)) EmptyCoroutineContext else Dispatchers.Default
        blurring = coroutineScope.launch(start = CoroutineStart.UNDISPATCHED) {
            while (true) {
                val next = shape?.takeIf { it != blurs?.shape } ?: break
                blurs = withContext(context) { next.blur() }
            }
        }
    }

    private fun DrawScope.softness() =
        ((scale + SMALL_EXTRA).toPx() * style.softness).coerceAtLeast(0.5f)

    override fun DrawScope.setUniforms(shader: PlatformShader, topLeft: Offset) {
        shader.setPress(press)
        shader.setUniform("origin", topLeft.x, topLeft.y)
        shader.setUniform("maskScale", MASK_SCALE)
        shader.setUniform("softness", softness())
        shader.setUniform("depth", style.depth)
        shader.setUniform("frost", style.frost)
        shader.setUniform("shine", style.shine)
        shader.setUniform("glow", style.glow)
        shader.setUniform("pale", style.pale)
        shader.setUniform("texture", style.texture)
        shader.setUniform("thickness", style.thickness)
        shader.setUniform("emission", if (style.glows) GLOW else 0f)
        shader.setUniform("onePoint", density)
        shader.setUniform("shapeSize", scale.toPx())
    }
}

/**
 * True blurs right while drawing, for something that has to be complete in its first frame. Not for
 * anything that moves.
 */
internal val LocalEtchesAtOnce = staticCompositionLocalOf { false }

/** All that the blurs of a [mask] depend on. All sizes are in pixels of the mask. */
private data class EtchShape(
    val mask: ImageBitmap,
    /** Room for the blurs around the mask. */
    val margin: Int,
    val softness: Float,
    val size: Float,
    val thickness: Float,
    val hasAura: Boolean,
) {
    /** All at the same time, where there are threads for it. */
    suspend fun blur(): EtchBlurs = coroutineScope {
        val hollow = async { mask.blurred(softness * 0.9f, margin, scale = 1f) }
        val halo = async { wide(size * 0.11f) }
        val shadow = async { wide((softness + thickness * size * 0.05f) * 0.8f) }
        val aura = async { if (hasAura) wide(size * 0.265f) else NO_AURA }
        EtchBlurs(this@EtchShape, hollow.await(), halo.await(), shadow.await(), aura.await())
    }

    private fun wide(sigma: Float) = mask.blurred(sigma, margin, WIDE_SCALE)
}

/**
 * The blurred images of a [shape] that the shader is made of. Made once for as long as the shape
 * stays the same, however the light moves.
 */
private class EtchBlurs(
    val shape: EtchShape,
    private val hollow: ImageBitmap,
    private val halo: ImageBitmap,
    private val shadow: ImageBitmap,
    private val aura: ImageBitmap,
) {
    fun setImages(shader: PlatformShader) {
        shader.setUniform("mapMargin", shape.margin.toFloat())
        shader.setUniform("wideScale", WIDE_SCALE)
        shader.setImage("hollowMap", hollow)
        shader.setImage("haloMap", halo)
        shader.setImage("shadowMap", shadow)
        shader.setImage("auraMap", aura)
    }
}

private data class EtchMaskElement(
    val contentKey: Any?,
    val live: Boolean,
) : ModifierNodeElement<EtchMaskNode>() {
    override fun create() = EtchMaskNode(live)

    // Only called if one of the two has changed.
    override fun update(node: EtchMaskNode) {
        node.live = live
        node.invalidateDraw()
        node.keepUp()
    }
}

// The content can need a few frames for a change, such as to scroll to the cursor.
private const val FRAMES_AFTER_CHANGE = 10

// Fits into the time a cursor is on or off, so that it blinks evenly.
private const val LIVE_MILLIS = 250L

/** Draws the content into the mask of the [EtchedNode] around it instead of on the screen. */
private class EtchMaskNode(var live: Boolean) :
    Modifier.Node(), DrawModifierNode, CompositionLocalConsumerModifierNode {

    private var redrawing: Job? = null

    override fun onAttach() {
        if (live) keepUp()
    }

    /** Draws the content again for a moment, and after that now and then while it is [live]. */
    fun keepUp() {
        redrawing?.cancel()
        redrawing = coroutineScope.launch {
            repeat(FRAMES_AFTER_CHANGE) { redraw() }
            while (live) {
                // Every frame that is waited for makes the whole screen draw, so not all the time.
                if (!currentValueOf(LocalGlassScene).isLively) delay(LIVE_MILLIS)
                redraw()
            }
        }
    }

    private suspend fun redraw() = withFrameNanos { invalidateDraw() }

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
