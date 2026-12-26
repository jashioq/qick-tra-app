package com.jan.quicktra.presentation.onboarding.onboarding1

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalWindowInfo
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
import androidx.compose.ui.util.lerp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import com.jan.quicktra.presentation.main.BAR_GAP
import com.jan.quicktra.presentation.main.BAR_HEIGHT
import com.jan.quicktra.presentation.main.EDGE_PADDING
import com.jan.quicktra.ui.glass.LivelyEffect
import com.jan.quicktra.ui.glass.LocalGlassScene
import com.jan.quicktra.ui.glass.litByScene
import kotlin.math.roundToInt
import kotlinx.coroutines.flow.first

// As many rows as fit, and they share the height.
private val MIN_ROW_HEIGHT = 74.dp
private val MAX_ROW_HEIGHT = 110.dp

// As shares of the height of a row. The baseline is measured from its top.
private const val FONT_SIZE = 0.66f
private const val BASELINE = 0.72f
private const val GAP = 0.6f

/** Of the rows, per second. Different, so that they never line up. */
private val SPEEDS = listOf(44.dp, 60.dp, 50.dp, 68.dp, 47.dp, 63.dp, 54.dp)

/** How far each row is further along at the start than the one above it, as a share of its length. */
private const val ROW_SHIFT = 0.38f

/** Over which what is heard fades out, and right behind that what is written fades in. A share of the font size. */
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
 */
@Composable
internal fun PhraseShowcase(
    modifier: Modifier = Modifier,
    rows: List<List<HeardPhrase>> = HEARD_PHRASES,
) {
    val density = LocalDensity.current
    val window = LocalWindowInfo.current
    val insets = WindowInsets.safeDrawing
    val space = with(density) { (window.containerSize.height - insets.getTop(this) - insets.getBottom(this)).toDp() } -
        (EDGE_PADDING + BAR_HEIGHT + BAR_GAP) * 2
    val rowCount = (space / MIN_ROW_HEIGHT).toInt().coerceIn(1, rows.size)
    val rowHeight = (space / rowCount).coerceIn(MIN_ROW_HEIGHT, MAX_ROW_HEIGHT)

    val measurer = rememberTextMeasurer(cacheSize = 0)
    val measuredRows = remember(measurer, density, rows, rowCount, rowHeight) {
        rows.take(rowCount).map { PhraseRow(it, measurer, density, rowHeight) }
    }

    val scene = LocalGlassScene.current
    val lifecycleOwner = LocalLifecycleOwner.current
    var nanos by remember { mutableLongStateOf(0L) }
    LaunchedEffect(scene, lifecycleOwner) {
        // The app starts in the dark.
        snapshotFlow { scene.isLit }.first { it }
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
            .acrossTheScreen(window.containerSize.width)
            .height(rowHeight * rowCount)
            .litByScene()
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

/** As wide as the screen, even though the parent has a padding on both sides. */
private fun Modifier.acrossTheScreen(screenWidth: Int) = layout { measurable, constraints ->
    val placeable = measurable.measure(constraints.copy(minWidth = screenWidth, maxWidth = screenWidth))
    val width = screenWidth.coerceIn(constraints.minWidth, constraints.maxWidth)
    layout(width, placeable.height) { placeable.place(((width - screenWidth) / 2f).roundToInt(), 0) }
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
        val edge = edge(index, left, turned)
        scope.draw(heard[index], index, left, isTurning = turned > 0f) {
            Brush.horizontalGradient(0f to Color.Transparent, 1f to Color.White, startX = edge - fade, endX = edge)
        }
    }

    fun drawWritten(scope: DrawScope, index: Int, left: Float, turned: Float) {
        val edge = edge(index, left, turned) - fade
        scope.draw(written[index], index, left, isTurning = turned < 1f) {
            Brush.horizontalGradient(0f to Color.White, 1f to Color.Transparent, startX = edge - fade, endX = edge)
        }
    }

    /** Sweeps over a phrase from the left while it turns. Left of it is what is written. */
    private fun edge(index: Int, left: Float, turned: Float): Float {
        val center = left + items.widths[index] / 2f
        val half = textWidths[index] / 2f
        return lerp(center - half, center + half + 2f * fade, turned)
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
