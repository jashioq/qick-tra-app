package com.jan.quicktra.ui.glass

import androidx.compose.runtime.Composable
import androidx.compose.ui.ImageComposeScene
import androidx.compose.ui.unit.Density
import org.jetbrains.skia.Bitmap
import org.jetbrains.skia.Image

internal class Pixels(private val width: Int, val bytes: ByteArray) {
    fun channel(x: Int, y: Int, channel: Int) = bytes[(y * width + x) * 4 + channel].toInt() and 255
}

internal fun Image.pixels() = Pixels(width, Bitmap.makeFromImage(this).readPixels()!!)

/** Draws [content] offscreen at iPhone density. */
internal fun render(width: Int, height: Int, content: @Composable () -> Unit): Pixels {
    val scene = ImageComposeScene(width, height, Density(3f), content = content)
    try {
        // Positions are only known after the first layout, so the second frame is the settled one.
        scene.render(0L)
        return scene.render(16_000_000L).pixels()
    } finally {
        scene.close()
    }
}
