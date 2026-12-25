package com.jan.quicktra.ui.glass

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.dp

private const val WARM_UP_FRAMES = 3

/**
 * Draws every kind of glass once, as small as possible, in every way the app does. Put it behind
 * something opaque when the app starts.
 *
 * The GPU compiles a shader when it is first drawn, which takes up to some 100 ms, and again when it
 * is first drawn in another way, such as faded or between two pixels. Without this, that would
 * happen in the middle of the first animation that needs it.
 */
@Composable
fun GlassWarmUp() {
    var isWarm by remember { mutableStateOf(false) }
    if (isWarm) return
    LaunchedEffect(Unit) {
        repeat(WARM_UP_FRAMES) { withFrameNanos {} }
        isWarm = true
    }

    // It is gone before anything could be blurred in the background.
    CompositionLocalProvider(LocalEtchesAtOnce provides true) {
        GlassScene(rememberLightState()) {
            Samples()
            // As content that fades in or out.
            Samples(Modifier.graphicsLayer { alpha = 0.5f })
            // As a screen that opens.
            Samples(
                Modifier.graphicsLayer {
                    alpha = 0.5f
                    scaleX = 0.93f
                    scaleY = 0.93f
                },
            )
            // A sheet, and what is under one.
            val sheet = LocalGlassScene.current.sheet
            LaunchedEffect(sheet) { sheet.openAtOnce { Glass() } }
        }
    }
}

@Composable
private fun Samples(modifier: Modifier = Modifier) {
    Box(modifier) {
        Glass()
        // Edges between two pixels are smoothed, which is a shader of its own.
        Glass(
            Modifier.graphicsLayer {
                translationX = 0.5f
                translationY = 0.5f
            },
        )
    }
}

@Composable
private fun Glass(modifier: Modifier = Modifier) {
    Box(modifier.size(40.dp)) {
        FrostedBackground()
        Box(Modifier.size(40.dp).glassPlate())
        // Their halos end on a whole pixel and between two.
        EtchedIcon(GlassIcons.Play, size = 20.dp)
        EtchedIcon(GlassIcons.Play, size = 21.dp, modifier = Modifier.offset(x = 1.dp))
    }
}
