package com.jan.quicktra.presentation.main.screen1

import androidx.compose.runtime.Composable
import androidx.compose.ui.tooling.preview.Preview
import com.jan.quicktra.ui.glass.FrostedGlass

/** Only the glass for now. Elements that react to the light go in its content block. */
@Composable
fun Screen1Screen() {
    FrostedGlass()
}

@Preview
@Composable
private fun Screen1ScreenPreview() {
    FrostedGlass()
}
