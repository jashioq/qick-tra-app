package com.jan.quicktra.ui.glass

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.drawscope.ContentDrawScope
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.node.CompositionLocalConsumerModifierNode
import androidx.compose.ui.node.DrawModifierNode
import androidx.compose.ui.node.GlobalPositionAwareModifierNode
import androidx.compose.ui.node.currentValueOf
import androidx.compose.ui.node.findNearestAncestor
import com.jan.quicktra.ui.glass.shader.PlatformShader
import com.jan.quicktra.ui.glass.shader.createPlatformShader
import com.jan.quicktra.ui.glass.shader.setSceneUniforms

/** Fills the component with a shader that works in the coordinates of the whole [GlassScene]. */
internal abstract class SceneDrawNode(shaderSource: String) :
    Modifier.Node(),
    DrawModifierNode,
    GlobalPositionAwareModifierNode,
    CompositionLocalConsumerModifierNode {

    private val shader = createPlatformShader(shaderSource)
    private var topLeft by mutableStateOf(Offset.Zero)

    /** Of the [glassClickable] that this belongs to, if it can be clicked. */
    open val press: GlassPress? get() = pressAround
    private var pressAround: GlassPress? = null

    /** False where custom shaders are not available (Android below 13). */
    val hasShader: Boolean get() = shader != null

    /** Sets what the shader needs besides the scene. [topLeft] is the component's in the scene. */
    protected open fun DrawScope.setUniforms(shader: PlatformShader, topLeft: Offset) = Unit

    /** False if the shader stands in for the content instead of going behind it. */
    protected open val showsContent: Boolean get() = true

    /** How far outside the component the shader also draws, in pixels. */
    protected open fun DrawScope.bleed(): Float = 0f

    /**
     * Runs before each draw, for a shader that needs the content itself. False if it can't draw yet.
     */
    protected open fun ContentDrawScope.prepare(shader: PlatformShader): Boolean = true

    /** Drawn instead if there is no shader, see [hasShader]. */
    protected open fun DrawScope.drawWithoutShader(scene: GlassSceneState) = Unit

    override fun onAttach() {
        pressAround = (findNearestAncestor(GlassPressNode::class) as? GlassPressNode)?.press
    }

    override fun onGloballyPositioned(coordinates: LayoutCoordinates) {
        topLeft = currentValueOf(LocalGlassScene).positionOf(coordinates)
    }

    override fun ContentDrawScope.draw() {
        val scene = currentValueOf(LocalGlassScene)
        if (shader != null) {
            if (!prepare(shader)) return
            shader.setSceneUniforms(scene, currentValueOf(LocalGlassSurface), density = this)
            setUniforms(shader, topLeft)
            translate(-topLeft.x, -topLeft.y) {
                val bleed = bleed()
                drawRect(
                    brush = shader.toBrush(),
                    topLeft = topLeft - Offset(bleed, bleed),
                    size = Size(size.width + 2 * bleed, size.height + 2 * bleed),
                )
            }
        } else {
            drawWithoutShader(scene)
        }
        if (showsContent || shader == null) drawContent()
    }
}
