package com.jan.quicktra.presentation.main.screen1

import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import com.jan.quicktra.ui.glass.FrostedGlass
import com.jan.quicktra.ui.glass.GlassPillButton

/** The glass with one empty button on it. It does nothing yet. */
@Composable
fun Screen1Screen() {
    FrostedGlass {
        GlassPillButton(onClick = {}, modifier = Modifier.align(Alignment.Center))
    }
}

@Preview
@Composable
private fun Screen1ScreenPreview() {
    Screen1Screen()
}
