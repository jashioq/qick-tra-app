package com.jan.quicktra.ui.glass

import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.ContentDrawScope
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.layer.GraphicsLayer
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.node.CompositionLocalConsumerModifierNode
import androidx.compose.ui.node.DrawModifierNode
import androidx.compose.ui.node.ModifierNodeElement
import androidx.compose.ui.node.currentValueOf
import androidx.compose.ui.node.requireGraphicsContext
import androidx.compose.ui.unit.dp
import com.jan.quicktra.ui.glass.shader.PlatformShader
import com.jan.quicktra.ui.glass.shader.SHEET_SHADER
import com.jan.quicktra.ui.glass.shader.createPlatformShader
import com.jan.quicktra.ui.glass.shader.setSceneUniforms

internal val CORNER_RADIUS = 46.dp
private val EDGE_WIDTH = 26.dp

/** How frosted it is: a little, so that what is under it can still be made out. */
private val BLUR = 7.dp
private const val MILKINESS = 0.5f
private const val SHINE = 1.1f

private val SHADOW_REACH = 44.dp
private const val SHADOW = 0.4f

/** How dark it gets under the sheet, on top of the light being further away. */
private const val DARKENING = 0.12f

/** How far out of focus everything under the sheet gets. */
private val BACKDROP_BLUR = 2.5.dp

/**
 * Moves the content away from the viewer and the light, and out of focus, as the [sheet] comes up over
 * it. Also draws the glass of the sheet, but not what is on it. Has to fill the scene.
 */
internal fun Modifier.recedingUnder(sheet: GlassSheetState): Modifier = this then RecedingElement(sheet)

private data class RecedingElement(val sheet: GlassSheetState) : ModifierNodeElement<RecedingNode>() {
    override fun create() = RecedingNode(sheet)
    override fun update(node: RecedingNode) {
        node.sheet = sheet
    }
}

/**
 * Draws the content and the glass of the [sheet] over it in one go. Everything under a sheet is there
 * twice, around it and in it, and to draw all of that glass is by far the most work of a frame. So it
 * is drawn into a layer once, and a single shader makes both out of that.
 */
private class RecedingNode(var sheet: GlassSheetState) :
    Modifier.Node(), DrawModifierNode, CompositionLocalConsumerModifierNode {

    private val shader = createPlatformShader(SHEET_SHADER)
    private var layer: GraphicsLayer? = null

    override fun onDetach() {
        layer?.let(requireGraphicsContext()::releaseGraphicsLayer)
        layer = null
    }

    override fun ContentDrawScope.draw() {
        if (sheet.progress <= 0f || sheet.place.isEmpty) return drawContent()

        val layer = layer ?: requireGraphicsContext().createGraphicsLayer().also { layer = it }
        layer.record {
            scale(sheet.backdropScale) { this@draw.drawContent() }
            drawRect(Color.Black, alpha = (DARKENING * sheet.progress).coerceIn(0f, 1f))
        }
        if (shader != null) {
            setUniforms(shader)
            layer.renderEffect = shader.toEffect(
                sharp = "sharp",
                // These stay the same while it moves: the GPU has a shader for each size of a blur, and
                // would have to compile them on the way.
                blurs = mapOf("soft" to BACKDROP_BLUR.toPx(), "blurred" to BLUR.toPx()),
            )
        }
        drawLayer(layer)
        if (shader == null) {
            val bounds = sheet.bounds
            drawRoundRect(
                currentValueOf(LocalGlassScene).frost.color,
                bounds.topLeft,
                bounds.size,
                CornerRadius(cornerRadius()),
            )
        }
    }

    private fun DrawScope.cornerRadius() =
        minOf(CORNER_RADIUS.toPx() * sheet.scale, sheet.bounds.minDimension / 2f)

    private fun DrawScope.setUniforms(shader: PlatformShader) {
        val bounds = sheet.bounds
        val progress = sheet.progress.coerceAtMost(1f)
        shader.setSceneUniforms(currentValueOf(LocalGlassScene), sheet.surface, density = this)
        shader.setUniform("center", bounds.center.x, bounds.center.y)
        shader.setUniform("halfSize", bounds.width / 2f, bounds.height / 2f)
        shader.setUniform("cornerRadius", cornerRadius())
        shader.setUniform("edgeWidth", minOf(EDGE_WIDTH.toPx() * sheet.scale, cornerRadius()))
        shader.setUniform("onePoint", density)
        shader.setUniform("shine", SHINE)
        shader.setUniform("minReflection", 0.6f)
        shader.setUniform("milkiness", MILKINESS)
        shader.setUniform("defocus", progress)
        shader.setUniform("shadow", SHADOW * progress)
        shader.setUniform("shadowReach", SHADOW_REACH.toPx())
    }
}
