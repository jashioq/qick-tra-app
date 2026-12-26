package com.jan.quicktra.presentation.onboarding

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em

// Not in sp: it is as large as fits already.
private val FONT_SIZE = 50.dp
private val LOW_FONT_SIZE = 36.dp
private const val LINE_HEIGHT = 1.02f

private val WRITTEN_WEIGHT = FontWeight.ExtraBold
private val HEARD_WEIGHT = FontWeight.Normal
private const val HEARD_ALPHA = 0.55f

/**
 * The large text at the top of the onboarding. On a screen that is wider than high, it is a single line.
 *
 * @param text with a line break where it should have one.
 * @param heard how [text] sounds, with as many lines. It is there first, and turns into [text].
 * @param turned how much of it has, from 0 to 1. Only read while drawing.
 */
@Composable
internal fun Headline(
    text: String,
    modifier: Modifier = Modifier,
    heard: String? = null,
    turned: () -> Float = { 1f },
) = BoxWithConstraints(modifier.fillMaxWidth()) {
    val window = LocalWindowInfo.current.containerSize
    val isLow = window.width > window.height
    val lines = text.toLines(isLow)
    val heardLines = heard?.toLines(isLow)

    val density = LocalDensity.current
    val measurer = rememberTextMeasurer()
    val maxWidth = constraints.maxWidth
    val fontSize = remember(measurer, density, lines, heardLines, maxWidth) {
        val largest = with(density) { (if (isLow) LOW_FONT_SIZE else FONT_SIZE).toSp() }
        val widest = maxOf(
            measurer.widest(lines, style(largest, WRITTEN_WEIGHT)),
            measurer.widest(heardLines.orEmpty(), style(largest, HEARD_WEIGHT)),
        )
        largest * (maxWidth.toFloat() / widest).coerceAtMost(1f)
    }
    val fade = with(density) { fontSize.toPx() } * HEADLINE_FADE

    Column(
        Modifier.clearAndSetSemantics {
            contentDescription = lines.joinToString(" ")
            heading()
        },
    ) {
        lines.forEachIndexed { index, line ->
            // One line after the other.
            val lineTurned = { (turned() * lines.size - index).coerceIn(0f, 1f) }
            Box(Modifier.fillMaxWidth()) {
                heardLines?.getOrNull(index)?.let {
                    HeadlineLine(it, style(fontSize, HEARD_WEIGHT), Modifier.sweptOut(fade, HEARD_ALPHA, lineTurned))
                }
                HeadlineLine(line, style(fontSize, WRITTEN_WEIGHT), Modifier.sweptIn(fade, lineTurned))
            }
        }
    }
}

private const val HEADLINE_FADE = 0.7f

@Composable
private fun HeadlineLine(text: String, style: TextStyle, modifier: Modifier) =
    // As wide as the parent, so that both are swept at the same speed.
    Text(text, modifier.fillMaxWidth(), style = style, maxLines = 1, softWrap = false)

private fun String.toLines(isLow: Boolean) = if (isLow) listOf(replace('\n', ' ')) else lines()

private fun style(fontSize: TextUnit, weight: FontWeight) = TextStyle(
    color = Color.White,
    fontSize = fontSize,
    fontWeight = weight,
    letterSpacing = (-0.025f).em,
    lineHeight = fontSize * LINE_HEIGHT,
)

private fun TextMeasurer.widest(lines: List<String>, style: TextStyle): Int =
    lines.maxOfOrNull { measure(it, style, maxLines = 1, softWrap = false).size.width } ?: 1
