package com.jan.quicktra.ui.glass

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit

// Room around the content for parts that stick out of its bounds, as a share of its size.
private const val MARGIN = 0.12f

/** Text [etched] into the glass. */
@Composable
fun EtchedText(
    text: String,
    fontSize: TextUnit,
    modifier: Modifier = Modifier,
    weight: FontWeight = FontWeight.Bold,
    style: EtchStyle = EtchStyle(),
) = EtchedText(AnnotatedString(text), fontSize, modifier, weight, style)

/** The same for text with spans. Of their colors, only the alpha counts. */
@Composable
fun EtchedText(
    text: AnnotatedString,
    fontSize: TextUnit,
    modifier: Modifier = Modifier,
    weight: FontWeight = FontWeight.Bold,
    style: EtchStyle = EtchStyle(),
) {
    val scale = with(LocalDensity.current) { fontSize.toDp() }
    Text(
        text = text,
        modifier = modifier.etched(scale, style).padding(scale * MARGIN),
        // Seen only where there are no shaders.
        color = Color.White,
        fontSize = fontSize,
        fontWeight = weight,
        lineHeight = fontSize * 1.2f,
    )
}

/**
 * An icon [etched] into the glass.
 *
 * @param contentDescription what a screen reader says. Null if text next to it says the same.
 */
@Composable
fun EtchedIcon(
    icon: ImageVector,
    size: Dp,
    modifier: Modifier = Modifier,
    contentDescription: String? = null,
    style: EtchStyle = EtchStyle(),
) {
    Image(
        imageVector = icon,
        contentDescription = contentDescription,
        modifier = modifier.etched(size, style).padding(size * MARGIN).size(size),
    )
}
