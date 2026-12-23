package com.jan.quicktra.ui.glass

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.addPathNodes
import androidx.compose.ui.unit.dp

/** PROTOTYPE. A few Material icons, to have something to etch. */
object EtchIcons {
    val Heart = icon(
        "M12 21.35l-1.45-1.32C5.4 15.36 2 12.28 2 8.5 2 5.42 4.42 3 7.5 3c1.74 0 3.41.81 4.5 2.09" +
            "C13.09 3.81 14.76 3 16.5 3 19.58 3 22 5.42 22 8.5c0 3.78-3.4 6.86-8.55 11.54z",
    )
    val Star = icon(
        "M12 17.27L18.18 21l-1.64-7.03L22 9.24l-7.19-.61L12 2 9.19 8.63 2 9.24l5.46 4.73L5.82 21z",
    )
    val Play = icon("M8 5v14l11-7z")
    val Previous = icon("M6 6h2v12H6zm3.5 6l8.5 6V6z")
    val Bolt = icon("M7 2v11h3v9l7-12h-4l4-8z")
    val Home = icon("M10 20v-6h4v6h5v-8h3L12 3 2 12h3v8z")
    val Add = icon("M19 13h-6v6h-2v-6H5v-2h6V5h2v6h6v2z")

    private fun icon(path: String) = ImageVector.Builder(
        defaultWidth = 24.dp,
        defaultHeight = 24.dp,
        viewportWidth = 24f,
        viewportHeight = 24f,
    ).addPath(addPathNodes(path), fill = SolidColor(Color.White)).build()
}
