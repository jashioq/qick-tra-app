package com.jan.quicktra.ui.glass

import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.ClipOp
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.ContentDrawScope
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.layer.GraphicsLayer
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.node.CompositionLocalConsumerModifierNode
import androidx.compose.ui.node.DrawModifierNode
import androidx.compose.ui.node.ModifierNodeElement
import androidx.compose.ui.node.currentValueOf
import androidx.compose.ui.node.requireGraphicsContext
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import com.jan.quicktra.ui.glass.shader.SHEET_SHADER
import com.jan.quicktra.ui.glass.shader.createPlatformShader
import com.jan.quicktra.ui.glass.shader.setSceneUniforms
import kotlin.math.ceil
import kotlin.math.floor

private val CORNER_RADIUS = 46.dp
private val EDGE_WIDTH = 26.dp

/** How frosted it is: a little, so that what is under it can still be made out. */
private val BLUR = 7.dp
private const val MILKINESS = 0.5f
private const val SHINE = 1.1f

private val SHADOW_REACH = 44.dp
private const val SHADOW = 0.4f

/** How dark it gets under the sheet, on top of the light being further away. */
private const val DARKENING = 0.12f

/** Moves the content away from the viewer and the light as the [sheet] comes up over it. */
internal fun Modifier.recedingUnder(sheet: GlassSheetState): Modifier = this then RecedingElement(sheet)

private data class RecedingElement(val sheet: GlassSheetState) : ModifierNodeElement<RecedingNode>() {
    override fun create() = RecedingNode(sheet)
    override fun update(node: RecedingNode) {
        node.sheet = sheet
    }
}

private class RecedingNode(var sheet: GlassSheetState) : Modifier.Node(), DrawModifierNode {

    private var layer: GraphicsLayer? = null

    override fun onDetach() {
        layer?.let(requireGraphicsContext()::releaseGraphicsLayer)
        layer = null
        sheet.backdrop = null
    }

    override fun ContentDrawScope.draw() {
        if (sheet.progress <= 0f) return drawContent()

        val layer = layer ?: requireGraphicsContext().createGraphicsLayer().also { layer = it }
        layer.record { this@draw.drawContent() }
        sheet.backdrop = layer
        // The sheet draws what is under its middle itself, so it would only be drawn for nothing.
        val hidden = sheet.bounds.let {
            val corner = CORNER_RADIUS.toPx() * sheet.scale
            Rect(it.left + 2f, it.top + corner, it.right - 2f, it.bottom - corner)
        }
        if (hidden.height > 0f) {
            clipRect(hidden.left, hidden.top, hidden.right, hidden.bottom, ClipOp.Difference) {
                drawReceded(layer, sheet)
            }
        } else {
            drawReceded(layer, sheet)
        }
    }
}

/** What is under the [sheet] as it looks from above, around the [center] of the scene. */
private fun DrawScope.drawReceded(
    backdrop: GraphicsLayer,
    sheet: GlassSheetState,
    center: Offset = this.center,
) {
    scale(sheet.backdropScale, pivot = center) { drawLayer(backdrop) }
    // Beyond the scene too, where the sheet can still take something in.
    val beyond = size.maxDimension
    drawRect(
        color = Color.Black,
        topLeft = Offset(-beyond, -beyond),
        size = Size(size.width + 2 * beyond, size.height + 2 * beyond),
        alpha = (DARKENING * sheet.progress).coerceIn(0f, 1f),
    )
}

/** The glass of the [sheet] itself. Has to fill the scene, as it goes by where the sheet is there. */
internal fun Modifier.sheetGlass(sheet: GlassSheetState): Modifier = this then SheetGlassElement(sheet)

private data class SheetGlassElement(val sheet: GlassSheetState) : ModifierNodeElement<SheetGlassNode>() {
    override fun create() = SheetGlassNode(sheet)
    override fun update(node: SheetGlassNode) {
        node.sheet = sheet
    }
}

private class SheetGlassNode(var sheet: GlassSheetState) :
    Modifier.Node(), DrawModifierNode, CompositionLocalConsumerModifierNode {

    private val shader = createPlatformShader(SHEET_SHADER)
    private var layer: GraphicsLayer? = null

    override fun onDetach() {
        layer?.let(requireGraphicsContext()::releaseGraphicsLayer)
        layer = null
    }

    override fun ContentDrawScope.draw() {
        val backdrop = sheet.backdrop
        if (sheet.progress <= 0f || sheet.place.isEmpty || backdrop == null) return
        val scene = currentValueOf(LocalGlassScene)
        val bounds = sheet.bounds
        val scale = sheet.scale
        val cornerRadius = minOf(CORNER_RADIUS.toPx() * scale, bounds.minDimension / 2f)
        if (shader == null) {
            return drawRoundRect(scene.frost.color, bounds.topLeft, bounds.size, CornerRadius(cornerRadius))
        }

        // With room for the shadow and for what the blur takes in from outside. On whole pixels.
        val reach = SHADOW_REACH.toPx()
        val area = bounds.inflate(reach)
        val topLeft = IntOffset(floor(area.left).toInt(), floor(area.top).toInt())
        val areaSize = IntSize(ceil(area.width).toInt() + 1, ceil(area.height).toInt() + 1)

        shader.setSceneUniforms(scene, sheet.surface, density = this)
        shader.setUniform("origin", topLeft.x.toFloat(), topLeft.y.toFloat())
        shader.setUniform("center", bounds.center.x, bounds.center.y)
        shader.setUniform("halfSize", bounds.width / 2f, bounds.height / 2f)
        shader.setUniform("cornerRadius", cornerRadius)
        shader.setUniform("edgeWidth", minOf(EDGE_WIDTH.toPx() * scale, cornerRadius))
        shader.setUniform("onePoint", density)
        shader.setUniform("shine", SHINE)
        shader.setUniform("minReflection", 0.6f)
        shader.setUniform("milkiness", MILKINESS)
        shader.setUniform("shadow", SHADOW * sheet.progress.coerceAtMost(1f))
        shader.setUniform("shadowReach", reach)

        val layer = layer ?: requireGraphicsContext().createGraphicsLayer().also { layer = it }
        val sceneCenter = center
        layer.record(size = areaSize) {
            translate(-topLeft.x.toFloat(), -topLeft.y.toFloat()) {
                drawReceded(backdrop, sheet, sceneCenter)
            }
        }
        layer.topLeft = topLeft
        layer.renderEffect = shader.toEffect(sharp = "sharp", blurred = "blurred", sigma = BLUR.toPx())
        drawLayer(layer)
    }
}
