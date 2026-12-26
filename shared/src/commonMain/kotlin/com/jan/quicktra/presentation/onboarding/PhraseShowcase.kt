package com.jan.quicktra.presentation.onboarding

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import com.jan.quicktra.ui.glass.LivelyEffect
import com.jan.quicktra.ui.glass.LocalGlassScene
import com.jan.quicktra.ui.glass.litByScene
import kotlinx.coroutines.flow.first

// As many rows as fit, and they share the height.
private val MIN_ROW_HEIGHT = 62.dp
private val MAX_ROW_HEIGHT = 110.dp

// As shares of the height of a row. The baseline is measured from its top.
private const val FONT_SIZE = 0.56f
private const val BASELINE = 0.69f
private const val GAP = 0.6f

// Behind the headline and the buttons, and how far it takes to get there.
private const val FAINT_ALPHA = 0.08f
private val CLEAR_FADE = 56.dp

/** Of the rows, per second. Different, so that they never line up. */
private val SPEEDS = listOf(44.dp, 60.dp, 50.dp, 68.dp, 47.dp, 63.dp, 54.dp)

/** How far each row is further along at the start than the one above it, as a share of its length. */
private const val ROW_SHIFT = 0.38f

/** Over which a phrase fades while it turns, as a share of the font size. */
private const val FADE_WIDTH = 0.6f

// Of what is heard, so that what is written stands out.
private const val HEARD_ALPHA = 0.6f
private val HEARD_WEIGHT = FontWeight.Normal
private val WRITTEN_WEIGHT = FontWeight.Bold

private const val NANOS_PER_SECOND = 1_000_000_000f

/** After a pause, it goes on from where it was. */
private const val MAX_FRAME_NANOS = 100_000_000L

/**
 * Rows of phrases that move from right to left without an end. They come in as they sound, and turn into
 * how they are written on their way across the screen. The light brings them out.
 *
 * @param height as many rows as fit into it, but always one. If those are more than [rows], they repeat.
 * @param clearTop from here to [clearBottom] nothing is in front of them, in pixels. Elsewhere they are faint.
 */
@Composable
internal fun PhraseShowcase(
    height: Dp,
    clearTop: () -> Int,
    clearBottom: () -> Int,
    modifier: Modifier = Modifier,
    rows: List<List<HeardPhrase>> = HEARD_PHRASES,
) {
    val density = LocalDensity.current
    val rowCount = (height / MIN_ROW_HEIGHT).toInt().coerceAtLeast(1)
    val rowHeight = (height / rowCount).coerceIn(MIN_ROW_HEIGHT, MAX_ROW_HEIGHT)

    val measurer = rememberTextMeasurer(cacheSize = 0)
    val measuredRows = remember(measurer, density, rows, rowCount, rowHeight) {
        List(rowCount) { PhraseRow(rows[it % rows.size], measurer, density, rowHeight) }
    }

    val scene = LocalGlassScene.current
    val lifecycleOwner = LocalLifecycleOwner.current
    var nanos by remember { mutableLongStateOf(0L) }
    LaunchedEffect(scene, lifecycleOwner) {
        // The app starts in the dark.
        snapshotFlow { scene.isVisible }.first { it }
        lifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
            var last = withFrameNanos { it }
            while (true) withFrameNanos {
                nanos += (it - last).coerceAtMost(MAX_FRAME_NANOS)
                last = it
            }
        }
    }
    LivelyEffect(true)

    // The time is only read while drawing, so a frame neither composes nor measures anything.
    fun DrawScope.drawRows(draw: DrawScope.(row: PhraseRow, index: Int, left: Float, turned: Float) -> Unit) {
        measuredRows.forEachIndexed { rowIndex, row ->
            val speed = SPEEDS[rowIndex % SPEEDS.size].toPx()
            val scrolled = row.items.length * ROW_SHIFT * rowIndex + nanos / NANOS_PER_SECOND * speed
            row.items.forEachVisible(scrolled, size.width) { index, left ->
                val turned = turnedAt(left + row.items.widths[index] / 2f, size.width)
                translate(top = row.height * rowIndex) { draw(row, index, left, turned) }
            }
        }
    }

    Box(
        modifier
            .fillMaxWidth()
            .height(rowHeight * rowCount)
            .litByScene()
            .faintOutside(clearTop, clearBottom)
            // It never stops changing, and the title says what it shows.
            .clearAndSetSemantics {},
    ) {
        // Each in a layer, in which a phrase can be faded out along its width.
        Canvas(
            Modifier.fillMaxSize().graphicsLayer {
                alpha = HEARD_ALPHA
                compositingStrategy = CompositingStrategy.Offscreen
            },
        ) {
            drawRows { row, index, left, turned ->
                if (turned < 1f) row.drawHeard(this, index, left, turned)
            }
        }
        Canvas(Modifier.fillMaxSize().graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }) {
            drawRows { row, index, left, turned ->
                if (turned > 0f) row.drawWritten(this, index, left, turned)
            }
        }
    }
}

/** Has to be in a layer, such as that of [litByScene]. */
private fun Modifier.faintOutside(top: () -> Int, bottom: () -> Int) = drawWithContent {
    drawContent()
    val faint = Color.White.copy(alpha = FAINT_ALPHA)
    val start = top().toFloat()
    // On a low screen there is little or nothing between them. A gradient needs some length.
    val end = bottom().toFloat().coerceAtLeast(start + 2f)
    val fade = CLEAR_FADE.toPx().coerceAtMost((end - start) / 2f)
    // One half each, because a gradient goes on beyond its ends.
    val middle = (start + end) / 2f
    drawRect(
        Brush.verticalGradient(listOf(faint, Color.White), startY = start, endY = start + fade),
        size = Size(size.width, middle),
        blendMode = BlendMode.DstIn,
    )
    drawRect(
        Brush.verticalGradient(listOf(Color.White, faint), startY = end - fade, endY = end),
        topLeft = Offset(0f, middle),
        size = Size(size.width, size.height - middle),
        blendMode = BlendMode.DstIn,
    )
}

/** Phrases that are measured once. Everything is in pixels. */
private class PhraseRow(phrases: List<HeardPhrase>, measurer: TextMeasurer, density: Density, rowHeight: Dp) {

    val height = with(density) { rowHeight.toPx() }
    private val fade = height * FONT_SIZE * FADE_WIDTH

    private val heard: List<TextLayoutResult>
    private val written: List<TextLayoutResult>

    init {
        // Not in sp from the start, because the rows are as high as they are.
        val fontSize = with(density) { (rowHeight * FONT_SIZE).toSp() }
        fun measure(text: String, weight: FontWeight) = measurer.measure(
            text = text,
            style = TextStyle(color = Color.White, fontSize = fontSize, fontWeight = weight),
            maxLines = 1,
            softWrap = false,
        )
        heard = phrases.map { measure(it.heard, HEARD_WEIGHT) }
        written = phrases.map { measure(it.written, WRITTEN_WEIGHT) }
    }

    private val textWidths = phrases.indices.map { maxOf(heard[it].size.width, written[it].size.width).toFloat() }
    val items = EndlessRow(textWidths.map { it + height * GAP })

    fun drawHeard(scope: DrawScope, index: Int, left: Float, turned: Float) {
        scope.draw(heard[index], index, left, isTurning = turned > 0f) {
            heardMask(edge(index, left, turned), fade)
        }
    }

    fun drawWritten(scope: DrawScope, index: Int, left: Float, turned: Float) {
        scope.draw(written[index], index, left, isTurning = turned < 1f) {
            writtenMask(edge(index, left, turned), fade)
        }
    }

    private fun edge(index: Int, left: Float, turned: Float): Float {
        val center = left + items.widths[index] / 2f
        val half = textWidths[index] / 2f
        return sweepEdge(center - half, center + half, fade, turned)
    }

    private inline fun DrawScope.draw(
        text: TextLayoutResult,
        index: Int,
        left: Float,
        isTurning: Boolean,
        mask: () -> Brush,
    ) {
        val width = items.widths[index]
        // On the baseline, because the fonts of the scripts are not equally high.
        drawText(text, topLeft = Offset(left + (width - text.size.width) / 2f, height * BASELINE - text.firstBaseline))
        if (isTurning) drawRect(mask(), Offset(left, 0f), Size(width, height), blendMode = BlendMode.DstIn)
    }
}
