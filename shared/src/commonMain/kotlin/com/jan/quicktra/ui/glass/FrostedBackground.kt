package com.jan.quicktra.ui.glass

import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.node.ModifierNodeElement
import com.jan.quicktra.ui.glass.shader.FROST_SHADER

/**
 * The frosted sheet with the light of the [GlassScene] behind it. Place it first on a screen, under
 * everything else.
 *
 * Nothing is blurred live: a soft gradient already looks like diffused light and costs very little.
 */
@Composable
fun FrostedBackground(modifier: Modifier = Modifier) {
    Spacer(modifier.fillMaxSize().then(FrostElement))
}

private data object FrostElement : ModifierNodeElement<FrostNode>() {
    override fun create() = FrostNode()
    override fun update(node: FrostNode) = Unit
}

private class FrostNode : SceneDrawNode(FROST_SHADER) {
    override fun DrawScope.drawWithoutShader(scene: GlassSceneState) = drawRect(scene.frost.color)
}
