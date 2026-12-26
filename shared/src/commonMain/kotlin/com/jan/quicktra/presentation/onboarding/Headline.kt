package com.jan.quicktra.presentation.onboarding

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import com.jan.quicktra.ui.glass.LocalGlassScene
import kotlinx.coroutines.flow.first

// Not in sp: it is as large as fits already.
private val FONT_SIZE = 50.dp
private val LOW_FONT_SIZE = 36.dp
private const val LINE_HEIGHT = 1.02f

/** Long enough to read the original. */
private const val START_MILLIS = 1_300f

/** How long the replacement takes for a width of the font size. */
private const val EM_MILLIS = 150f

/** How far a character comes up from below and goes up, as a share of the font size. */
private const val RISE = 0.32f

private const val ORIGINAL_ALPHA = 0.6f

/**
 * The large text at the top of the onboarding. It is there as [original] first, which is replaced by [text]
 * character by character once the scene is lit. After that, it shimmers from time to time. On a screen
 * that is wider than high, it is a single line.
 *
 * @param text with a line break where it should have one.
 * @param original the same in another language.
 */
@Composable
internal fun Headline(text: String, original: String, modifier: Modifier = Modifier) =
    BoxWithConstraints(modifier.fillMaxWidth()) {
        val window = LocalWindowInfo.current.containerSize
        val isLow = window.width > window.height
        val density = LocalDensity.current
        val measurer = rememberTextMeasurer(cacheSize = 0)
        val maxWidth = constraints.maxWidth
        val measured = remember(measurer, density, text, original, isLow, maxWidth) {
            MeasuredHeadline.fitting(original.toLines(isLow), text.toLines(isLow), isLow, maxWidth, measurer, density)
        }

        val scene = LocalGlassScene.current
        val endMillis = measured.endMillis
        var isReplaced by rememberSaveable { mutableStateOf(false) }
        // In real time.
        val millis = remember { Animatable(0f) }
        LaunchedEffect(scene, endMillis) {
            if (isReplaced) {
                millis.snapTo(endMillis)
                return@LaunchedEffect
            }
            // The app starts in the dark.
            snapshotFlow { scene.isLit }.first { it }
            val left = (endMillis - millis.value).coerceAtLeast(0f)
            millis.animateTo(endMillis, tween(left.toInt(), easing = LinearEasing))
            isReplaced = true
        }

        Spacer(
            Modifier
                .fillMaxWidth()
                .height(with(density) { measured.height.toDp() })
                .shimmer(isReplaced)
                .drawBehind { measured.draw(this, millis.value) }
                .clearAndSetSemantics {
                    contentDescription = text.replace('\n', ' ')
                    heading()
                },
        )
    }

private fun String.toLines(isLow: Boolean) = if (isLow) listOf(replace('\n', ' ')) else lines()

/** Both texts, line by line. In pixels. */
private class MeasuredHeadline(
    originalLines: List<String>,
    lines: List<String>,
    fontSize: Float,
    measurer: TextMeasurer,
    density: Density,
) {
    private val style = with(density) {
        TextStyle(
            color = Color.White,
            fontSize = fontSize.toSp(),
            fontWeight = FontWeight.ExtraBold,
            letterSpacing = (-0.02f).em,
            lineHeight = (fontSize * LINE_HEIGHT).toSp(),
        )
    }
    private val rise = fontSize * RISE
    private val old = originalLines.map { MeasuredLine(it, style, measurer) }
    private val new = lines.map { MeasuredLine(it, style, measurer) }
    private val rowCount = maxOf(old.size, new.size)
    private val lineHeight = (old + new).maxOf { it.height }

    // One line after the other.
    private val replacements = buildList {
        var start = START_MILLIS
        repeat(rowCount) { row ->
            val width = maxOf(old.getOrNull(row)?.width ?: 0f, new.getOrNull(row)?.width ?: 0f)
            add(LineReplacement(start, EM_MILLIS / fontSize, width).also { start = it.passedMillis })
        }
    }

    val width = (old + new).maxOf { it.width }
    val height = lineHeight * rowCount
    val endMillis = replacements.last().endMillis

    fun draw(scope: DrawScope, millis: Float) = replacements.forEachIndexed { row, replacement ->
        scope.translate(top = lineHeight * row) {
            old.getOrNull(row)?.draw(this) { x ->
                val gone = replacement.gone(x, millis)
                CharLook(alpha = (1f - gone) * ORIGINAL_ALPHA, top = -gone * rise)
            }
            new.getOrNull(row)?.draw(this) { x ->
                val arrived = replacement.arrived(x, millis)
                CharLook(alpha = arrived, top = (1f - arrived) * rise)
            }
        }
    }

    companion object {
        /** As large as it should be, or smaller if one of the lines is too long for that. */
        fun fitting(
            originalLines: List<String>,
            lines: List<String>,
            isLow: Boolean,
            maxWidth: Int,
            measurer: TextMeasurer,
            density: Density,
        ): MeasuredHeadline {
            val largestSize = with(density) { (if (isLow) LOW_FONT_SIZE else FONT_SIZE).toPx() }
            val largest = MeasuredHeadline(originalLines, lines, largestSize, measurer, density)
            val share = maxWidth / largest.width
            if (share >= 1f) return largest
            return MeasuredHeadline(originalLines, lines, largestSize * share, measurer, density)
        }
    }
}

private class CharLook(val alpha: Float, val top: Float)

/** A line whose characters can be drawn one by one, where they are in the whole line. */
private class MeasuredLine(text: String, style: TextStyle, measurer: TextMeasurer) {

    private val whole = measurer.measure(text, style, maxLines = 1, softWrap = false)
    private val chars = text.map { measurer.measure(it.toString(), style, maxLines = 1, softWrap = false) }
    private val lefts = text.indices.map { whole.getHorizontalPosition(it, usePrimaryDirection = true) }

    val width = whole.size.width.toFloat()
    val height = whole.size.height.toFloat()

    /** @param look of the character whose center is at x. */
    inline fun draw(scope: DrawScope, look: (x: Float) -> CharLook) = chars.forEachIndexed { index, char ->
        val charLook = look(lefts[index] + char.size.width / 2f)
        if (charLook.alpha > 0f) {
            val top = whole.firstBaseline - char.firstBaseline + charLook.top
            scope.drawText(char, topLeft = Offset(lefts[index], top), alpha = charLook.alpha)
        }
    }
}
