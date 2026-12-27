package com.jan.quicktra.ui.glass

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/** More than fits on any phone, so that the sheet scrolls and its content melts into its edge. */
private val TALLER_THAN_THE_SCREEN = 2_000.dp

/**
 * Draws one of everything that the first screen may not have, so that the GPU compiles the shaders for it now
 * and not in the middle of the animation that first needs it. That includes an open sheet, which draws all
 * under it in another way. Only for while [LightingUp] covers the scene.
 */
@Composable
internal fun ShaderWarmUp(scene: GlassSceneState) {
    DisposableEffect(scene) {
        val content = GlassSheetContent(maxHeight = 0.75f) {
            ScrollingColumn {
                Samples()
                Spacer(Modifier.height(TALLER_THAN_THE_SCREEN))
            }
        }
        scene.sheet.warmUp(content)
        onDispose { scene.sheet.endWarmUp() }
    }
    Samples()
}

@Composable
private fun Samples() {
    // Otherwise the etching would only be there a few frames later.
    CompositionLocalProvider(LocalEtchesAtOnce provides true) {
        // Nothing for a screen reader.
        Column(Modifier.clearAndSetSemantics {}) {
            Box(Modifier.glassPlate()) { EtchedText("Aa", 20.sp) }
            Box(Modifier.glassPlate()) { EtchedText("Aa", 20.sp, style = EtchStyle(glows = true)) }
            // Like a text field that fades, or a button that sinks in.
            Box(
                Modifier.graphicsLayer {
                    alpha = 0.5f
                    scaleX = 0.95f
                    scaleY = 0.95f
                }.glassPlate(),
            ) {
                EtchedText("Aa", 20.sp, style = EtchStyle(glows = true))
            }
            Spacer(Modifier.size(width = 200.dp, height = 56.dp).meltingPlates(gap = 12.dp, melt = { 0.5f }))
        }
    }
}
