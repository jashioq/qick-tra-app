package com.jan.quicktra.presentation.main.screen1

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.jan.quicktra.ui.glass.FrostedBackground
import com.jan.quicktra.ui.glass.GlassScene
import com.jan.quicktra.ui.glass.glassPlate
import com.jan.quicktra.ui.glass.rememberLightState

/** The frosted background with one empty glass button on it. It does nothing yet. */
@Composable
fun Screen1Screen() {
    Box(Modifier.fillMaxSize()) {
        FrostedBackground()
        Box(
            Modifier
                .align(Alignment.Center)
                .size(200.dp, 64.dp)
                .glassPlate()
                .clickable(
                    interactionSource = null,
                    indication = null,
                    role = Role.Button,
                    onClick = {},
                ),
        )
    }
}

@Preview
@Composable
private fun Screen1ScreenPreview() {
    GlassScene(rememberLightState()) { Screen1Screen() }
}
