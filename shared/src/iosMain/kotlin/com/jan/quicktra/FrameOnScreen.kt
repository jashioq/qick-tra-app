package com.jan.quicktra

import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.ui.uikit.LocalUIViewController
import com.jan.quicktra.ui.glass.LocalFrameOnScreen
import platform.QuartzCore.CALayer

/**
 * Lets [content] tell whether its frames get to the screen. Compose draws them in another thread and
 * drops those that it has no time for, without telling anyone. But each one that is shown is a new
 * content of the layer that Compose draws into.
 */
@Composable
internal fun ProvideFrameOnScreen(content: @Composable () -> Unit) {
    val controller = LocalUIViewController.current
    val frameOnScreen = remember(controller) {
        { buildList { addContentsOf(controller.view.layer) }.ifEmpty { null } }
    }
    CompositionLocalProvider(LocalFrameOnScreen provides frameOnScreen, content = content)
}

/** Of all layers inside, since nothing tells which one Compose draws into. The others don't change. */
private fun MutableList<Any>.addContentsOf(layer: CALayer) {
    layer.contents?.let { add(it) }
    layer.sublayers?.forEach { if (it is CALayer) addContentsOf(it) }
}
