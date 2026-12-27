package com.jan.quicktra.ui.glass

import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.ScrollableState
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.draggable
import androidx.compose.foundation.gestures.rememberDraggableState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.layout
import androidx.compose.ui.semantics.dismiss
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Velocity
import androidx.compose.ui.unit.dp
import kotlin.math.roundToInt

/** Between the sheet and the edges of the screen. */
private val SHEET_MARGIN = 10.dp
private val MAX_SHEET_WIDTH = 560.dp

/** Left free above the highest sheet, below the notch. */
private val ROOM_ABOVE = 40.dp
private val MAX_STRETCH = 90.dp

private val SHEET_PADDING = 20.dp
private val HANDLE_SPACE = 14.dp
private val HANDLE_WIDTH = 40.dp
private val HANDLE_HEIGHT = 5.dp
private val CONTENT_GAP = 12.dp

/** Over which the content melts into the glass where it scrolls out. */
private val EDGE_FADE = 56.dp

// From the edge inwards. Starts and ends softly, because the eye sees where a straight one does.
private val MELTING = Array(9) {
    val share = it / 8f
    share to Color.Black.copy(alpha = share * share * (3f - 2f * share))
}
private val CONTENT_PADDING = PaddingValues(start = SHEET_PADDING, end = SHEET_PADDING, bottom = SHEET_PADDING)

/**
 * A slab of frosted glass that comes up from the bottom of the [GlassScene], over all screens. It is
 * as high as its [content], and what doesn't fit on the screen scrolls. While it opens, everything
 * under it moves away from the light, and the sheet moves away from it too. The light itself goes to
 * the center of the scene, and stays there until the sheet closes. Tilting the phone pushes it around.
 *
 * It can be called anywhere inside the scene and takes no space there. A scene has one sheet: a second
 * one that opens takes the place of the first.
 *
 * @param onDismiss the user has closed it, by dragging it down or with a tap next to it. It is already
 * on its way then, so [isOpen] has to become false.
 */
@Composable
fun GlassBottomSheet(
    isOpen: Boolean,
    onDismiss: () -> Unit,
    content: @Composable ColumnScope.() -> Unit,
) {
    val currentContent by rememberUpdatedState(content)
    SheetEffect(isOpen, onDismiss, maxHeight = 1f) { ScrollingColumn { currentContent() } }
}

/**
 * The same for a long list. Only the [items] that can be seen are there, so it opens as fast as a short one.
 *
 * @param maxHeight of the whole sheet, as a share of the height of the scene.
 */
@Composable
fun GlassListSheet(
    isOpen: Boolean,
    onDismiss: () -> Unit,
    maxHeight: Float = 1f,
    items: LazyListScope.() -> Unit,
) {
    val currentItems by rememberUpdatedState(items)
    SheetEffect(isOpen, onDismiss, maxHeight) { ScrollingList { currentItems() } }
}

/** Opens and closes the sheet of the scene, and moves the light along. */
@Composable
private fun SheetEffect(
    isOpen: Boolean,
    onDismiss: () -> Unit,
    maxHeight: Float,
    body: @Composable () -> Unit,
) {
    val sheet = LocalGlassScene.current.sheet
    val currentOnDismiss by rememberUpdatedState(onDismiss)
    val currentBody by rememberUpdatedState(body)
    DisposableEffect(isOpen, sheet, maxHeight) {
        val owner = Any()
        if (isOpen) sheet.open(owner, onDismiss = { currentOnDismiss() }, GlassSheetContent(maxHeight) { currentBody() })
        onDispose { sheet.close(owner) }
    }
    LightTargetEffect(if (isOpen) CENTER else null)
    if (isOpen) TiltingLightEffect()
}

/** Shows the [sheet] over everything that comes before it. */
@Composable
internal fun GlassSheetHost(sheet: GlassSheetState) {
    val content = sheet.content ?: return
    Box(Modifier.fillMaxSize()) {
        // Keeps touches from what is under it. Gone as soon as it closes, to not be in the way.
        if (sheet.isOpen) {
            Spacer(
                Modifier.fillMaxSize().pointerInput(sheet) { detectTapGestures { sheet.dismiss() } },
            )
        }
        CompositionLocalProvider(LocalGlassSurface provides sheet.surface) {
            SheetContent(sheet, content)
        }
    }
}

@Composable
private fun SheetContent(sheet: GlassSheetState, content: GlassSheetContent) {
    Column(
        modifier = Modifier
            .sheetPlace(sheet, content.maxHeight)
            .semantics {
                dismiss {
                    sheet.dismiss()
                    true
                }
            }
            // A tap on it that hits nothing must not get through to what is next to it.
            .pointerInput(Unit) { detectTapGestures {} }
            .draggable(
                state = rememberDraggableState(sheet::drag),
                orientation = Orientation.Vertical,
                onDragStarted = { sheet.hold() },
                onDragStopped = { velocity -> sheet.release(velocity) },
            )
            .nestedScroll(remember(sheet) { SheetScrollConnection(sheet) })
            // Follows its content, also when that changes while it is open.
            .animateContentSize(spring(Spring.DampingRatioNoBouncy, Spring.StiffnessMediumLow))
            // What scrolls out at the bottom goes along the corners of the glass.
            .clip(RoundedCornerShape(CORNER_RADIUS)),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Spacer(
            Modifier
                .padding(vertical = HANDLE_SPACE)
                .etched(HANDLE_HEIGHT * 2, EtchStyle(glows = true))
                .padding(1.dp)
                .size(HANDLE_WIDTH, HANDLE_HEIGHT)
                .background(Color.White, CircleShape),
        )
        content.body()
    }
}

// Both only scroll if there is something to scroll. Otherwise the sheet itself is dragged, wherever the
// finger is.

@Composable
internal fun ScrollingColumn(content: @Composable ColumnScope.() -> Unit) {
    val state = rememberScrollState()
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .meltingEdges(
                hiddenAbove = { state.value.toFloat() },
                hiddenBelow = { (state.maxValue - state.value).toFloat() },
            )
            .verticalScroll(state, enabled = state.scrolls, overscrollEffect = null)
            .padding(CONTENT_PADDING),
        verticalArrangement = Arrangement.spacedBy(CONTENT_GAP),
        content = content,
    )
}

@Composable
private fun ScrollingList(items: LazyListScope.() -> Unit) {
    val state = rememberLazyListState()
    LazyColumn(
        modifier = Modifier.fillMaxWidth().meltingEdges(state::hiddenAbove, state::hiddenBelow),
        state = state,
        contentPadding = CONTENT_PADDING,
        verticalArrangement = Arrangement.spacedBy(CONTENT_GAP),
        userScrollEnabled = state.scrolls,
        overscrollEffect = null,
        content = items,
    )
}

private val ScrollableState.scrolls: Boolean get() = canScrollForward || canScrollBackward

// In pixels. Only exact close to the end, further away it is more than enough.

private fun LazyListState.hiddenAbove(): Float =
    if (firstVisibleItemIndex > 0) Float.MAX_VALUE else firstVisibleItemScrollOffset.toFloat()

private fun LazyListState.hiddenBelow(): Float {
    val info = layoutInfo
    val last = info.visibleItemsInfo.lastOrNull() ?: return 0f
    if (last.index < info.totalItemsCount - 1) return Float.MAX_VALUE
    return (last.offset + last.size + info.afterContentPadding - info.viewportEndOffset).toFloat()
}

/**
 * What scrolls out melts into the glass instead of being cut off. The fade grows with how much is hidden
 * past an edge, so there is none at the start and the end of the content.
 */
private fun Modifier.meltingEdges(hiddenAbove: () -> Float, hiddenBelow: () -> Float): Modifier = this
    .graphicsLayer {
        val fades = hiddenAbove() > 0f || hiddenBelow() > 0f
        compositingStrategy = if (fades) CompositingStrategy.Offscreen else CompositingStrategy.Auto
    }
    .drawWithContent {
        drawContent()
        val top = hiddenAbove().coerceIn(0f, EDGE_FADE.toPx())
        if (top > 0f) {
            drawRect(
                brush = Brush.verticalGradient(*MELTING, startY = 0f, endY = top),
                size = Size(size.width, top),
                blendMode = BlendMode.DstIn,
            )
        }
        val bottom = hiddenBelow().coerceIn(0f, EDGE_FADE.toPx())
        if (bottom > 0f) {
            drawRect(
                brush = Brush.verticalGradient(*MELTING, startY = size.height, endY = size.height - bottom),
                topLeft = Offset(0f, size.height - bottom),
                size = Size(size.width, bottom),
                blendMode = BlendMode.DstIn,
            )
        }
    }

/**
 * Lays the sheet out where it is when it is open, and moves it from there while drawing. So nothing is
 * measured or placed again while it moves.
 */
@Composable
private fun Modifier.sheetPlace(sheet: GlassSheetState, maxHeightShare: Float): Modifier {
    val insets = WindowInsets.safeDrawing
    return layout { measurable, constraints ->
        val margin = SHEET_MARGIN.roundToPx()
        val width = minOf(constraints.maxWidth - 2 * margin, MAX_SHEET_WIDTH.roundToPx())
        val maxHeight = minOf(
            constraints.maxHeight - margin - insets.getTop(this) - ROOM_ABOVE.roundToPx(),
            (constraints.maxHeight * maxHeightShare).roundToInt(),
        )
        val placeable = measurable.measure(
            Constraints(minWidth = width, maxWidth = width, maxHeight = maxHeight.coerceAtLeast(0)),
        )
        val x = (constraints.maxWidth - width) / 2
        val y = constraints.maxHeight - margin - placeable.height
        layout(constraints.maxWidth, constraints.maxHeight) {
            sheet.place = Rect(
                Offset(x.toFloat(), y.toFloat()),
                Size(width.toFloat(), placeable.height.toFloat()),
            )
            sheet.travel = (placeable.height + margin).toFloat()
            sheet.maxStretch = MAX_STRETCH.toPx()
            placeable.placeWithLayer(x, y) {
                transformOrigin = TransformOrigin(0.5f, 0f)
                scaleX = sheet.scale
                scaleY = sheet.scale
                translationY = sheet.shift
            }
        }
    }
}

/** Lets content that scrolls take the sheet along once it has reached its end. */
private class SheetScrollConnection(private val sheet: GlassSheetState) : NestedScrollConnection {

    override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset {
        // Back into its place first, and only then the content scrolls.
        val isAway = sheet.progress != 1f
        if (source != NestedScrollSource.UserInput || !isAway) return Offset.Zero
        val distance = (sheet.progress - 1f) * sheet.travel
        val isReturning = distance * available.y > 0f
        val consumed = when {
            !isReturning || sheet.progress > 1f -> available.y
            else -> available.y.coerceAtLeast(distance)
        }
        sheet.drag(consumed)
        return Offset(0f, consumed)
    }

    override fun onPostScroll(consumed: Offset, available: Offset, source: NestedScrollSource): Offset {
        if (source != NestedScrollSource.UserInput || available.y == 0f) return Offset.Zero
        sheet.drag(available.y)
        return Offset(0f, available.y)
    }

    override suspend fun onPreFling(available: Velocity): Velocity {
        if (sheet.progress == 1f) return Velocity.Zero
        sheet.release(available.y)
        return available
    }
}
