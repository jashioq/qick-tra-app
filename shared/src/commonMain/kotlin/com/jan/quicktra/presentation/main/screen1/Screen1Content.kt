package com.jan.quicktra.presentation.main.screen1

import androidx.compose.animation.core.EaseInOut
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.layout.layout
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.util.lerp
import com.jan.quicktra.domain.model.Translation
import com.jan.quicktra.ui.glass.EtchedIcon
import com.jan.quicktra.ui.glass.EtchedText
import com.jan.quicktra.ui.glass.FrostedBackground
import com.jan.quicktra.ui.glass.GlassScene
import com.jan.quicktra.ui.glass.etched
import com.jan.quicktra.ui.glass.glassClickable
import com.jan.quicktra.ui.glass.glassPlate
import com.jan.quicktra.ui.glass.meltingPlates
import com.jan.quicktra.ui.glass.rememberLightState
import kotlin.time.Instant
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.stringResource
import quicktra.shared.generated.resources.Res
import quicktra.shared.generated.resources.screen1_input_hint
import quicktra.shared.generated.resources.screen1_translate
import quicktra.shared.generated.resources.screen1_translation_error

private val BAR_HEIGHT = 56.dp
private val PLATE_GAP = 12.dp
private val SIDE_PADDING = 24.dp
private val TOP_PADDING = 16.dp
private val DOT_SIZE = 16.dp
private const val ERROR_MILLIS = 500

@Composable
fun Screen1Content(
    state: Screen1State,
    onAction: (Screen1Action) -> Unit,
    modifier: Modifier = Modifier,
) {
    val animation = remember { Screen1Animation() }
    val listState = rememberLazyListState()
    val newTranslationId by rememberUpdatedState(state.newTranslationId)

    LaunchedEffect(state.isBusy) {
        if (state.isBusy) {
            // The new translation joins the list at its top.
            launch { listState.animateScrollToItem(0) }
            animation.run(
                awaitTranslation = { snapshotFlow { newTranslationId }.first { it != null } },
            )
            onAction(Screen1Action.NewTranslationShown)
        } else {
            animation.separate()
        }
    }

    Box(modifier.fillMaxSize()) {
        FrostedBackground()
        BarAndList(
            barPosition = { animation.barPosition },
            bar = {
                TranslateBar(state, animation, onAction)
                ErrorPlate(state.error)
            },
            list = { TranslationList(state, animation, listState) },
        )
    }
}

/**
 * The [bar] with the [list] under it. Both move with [barPosition]: at 1 the bar is in its place, at
 * 0 it is above the screen and the list has moved up into its place. The bar always has the longer
 * way, so the two never touch.
 */
@Composable
private fun BarAndList(
    barPosition: () -> Float,
    bar: @Composable () -> Unit,
    list: @Composable () -> Unit,
) {
    val insets = WindowInsets.safeDrawing
    Layout(
        contents = listOf({ Column { bar() } }, { Box { list() } }),
        modifier = Modifier
            .fillMaxSize()
            .windowInsetsPadding(insets.only(WindowInsetsSides.Horizontal + WindowInsetsSides.Bottom))
            .padding(horizontal = SIDE_PADDING),
    ) { (bars, lists), constraints ->
        val top = insets.getTop(this) + TOP_PADDING.roundToPx()
        val position = barPosition()

        val barPlaceable = bars.single().measure(constraints.copy(minHeight = 0))
        val barTop = lerp(-barPlaceable.height, top, position)
        val listTop = top + lerp(0, barPlaceable.height + PLATE_GAP.roundToPx(), position)
        val listHeight = (constraints.maxHeight - listTop).coerceAtLeast(0)
        val listPlaceable = lists.single().measure(Constraints.fixed(constraints.maxWidth, listHeight))

        layout(constraints.maxWidth, constraints.maxHeight) {
            listPlaceable.place(0, listTop)
            barPlaceable.place(0, barTop)
        }
    }
}

/** The input and the button. They melt into one plate while the translation is being made. */
@Composable
private fun TranslateBar(
    state: Screen1State,
    animation: Screen1Animation,
    onAction: (Screen1Action) -> Unit,
) {
    val iconAlpha by animateFloatAsState(if (state.text.isNotBlank()) 1f else 0.5f)
    // Gone by the time the two plates have met.
    val contentAlpha = { (1f - 2f * animation.melt).coerceAtLeast(0f) }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(BAR_HEIGHT)
            .meltingPlates(gap = PLATE_GAP, melt = { animation.melt }),
        contentAlignment = Alignment.Center,
    ) {
        Row(horizontalArrangement = Arrangement.spacedBy(PLATE_GAP)) {
            PhraseInput(
                text = state.text,
                onTextChange = { onAction(Screen1Action.TextChanged(it)) },
                enabled = !state.isBusy,
                contentAlpha = contentAlpha,
                modifier = Modifier.weight(1f).fillMaxHeight(),
            )
            Box(
                modifier = Modifier
                    .size(BAR_HEIGHT)
                    .glassClickable(enabled = state.canTranslate) { center ->
                        onAction(Screen1Action.TranslateClicked(center))
                    },
                contentAlignment = Alignment.Center,
            ) {
                EtchedIcon(
                    icon = Screen1Icons.Play,
                    size = 34.dp,
                    modifier = Modifier.graphicsLayer { alpha = iconAlpha * contentAlpha() },
                    contentDescription = stringResource(Res.string.screen1_translate),
                )
            }
        }
        EtchedDot(isVisible = { animation.isDotVisible })
    }
}

/** Below the bar. First the gap to it opens, then the plate grows into the space after it. */
@Composable
private fun ErrorPlate(error: Screen1Error?) {
    val opening by animateFloatAsState(
        targetValue = if (error == null) 0f else 1f,
        animationSpec = tween(ERROR_MILLIS, easing = EaseInOut),
    )
    if (error == null && opening == 0f) return

    Layout(
        content = {
            Spacer(Modifier.glassPlate(cornerRadius = BAR_HEIGHT / 2))
            EtchedText(
                // There is only one kind so far. The text has to stay while the plate disappears.
                text = stringResource(Res.string.screen1_translation_error),
                fontSize = 17.sp,
                modifier = Modifier
                    // Only once the plate is high enough for it.
                    .graphicsLayer { alpha = ((opening - 0.8f) / 0.2f).coerceAtLeast(0f) }
                    .padding(horizontal = SIDE_PADDING, vertical = 16.dp),
            )
        },
    ) { (plate, text), constraints ->
        val gap = PLATE_GAP.roundToPx()
        val textPlaceable = text.measure(constraints.copy(minWidth = 0, minHeight = 0))
        val height = lerp(0, gap + textPlaceable.height, opening)
        val plateHeight = (height - gap).coerceAtLeast(0)
        val platePlaceable = plate.measure(Constraints.fixed(constraints.maxWidth, plateHeight))

        layout(constraints.maxWidth, height) {
            platePlaceable.place(0, gap)
            textPlaceable.place(0, gap)
        }
    }
}

@Composable
private fun TranslationList(
    state: Screen1State,
    animation: Screen1Animation,
    listState: LazyListState,
) {
    val showsNew = animation.showsNewTranslation
    // Until the bar has become one plate, there is no place for the new translation.
    val translations = state.translations.filter { showsNew || it.id != state.newTranslationId }

    // Without this, the list would stay on the item that was first before.
    SideEffect { if (showsNew && state.newTranslationId != null) listState.requestScrollToItem(0) }

    LazyColumn(
        state = listState,
        contentPadding = PaddingValues(bottom = TOP_PADDING),
        verticalArrangement = Arrangement.spacedBy(PLATE_GAP),
        userScrollEnabled = !state.isBusy,
    ) {
        items(translations, key = { it.id }) { translation ->
            TextPlate(
                text = translation.phrase,
                fontSize = 26.sp,
                reveal = animation.takeIf { translation.id == state.newTranslationId },
            )
        }
    }
}

/**
 * A plate as wide as the screen allows and as high as its etched [text] needs.
 *
 * @param reveal lets it start out like the melted bar, with a dot, and take in the text from there.
 */
@Composable
private fun TextPlate(
    text: String,
    fontSize: TextUnit,
    modifier: Modifier = Modifier,
    reveal: Screen1Animation? = null,
) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .glassPlate(cornerRadius = BAR_HEIGHT / 2)
            .growingFrom(BAR_HEIGHT) { reveal?.growth ?: 1f },
    ) {
        EtchedText(
            text = typed(text, progress = reveal?.typed ?: 1f),
            fontSize = fontSize,
            modifier = Modifier.padding(horizontal = SIDE_PADDING, vertical = 16.dp),
        )
        if (reveal != null) {
            Box(Modifier.matchParentSize(), contentAlignment = Alignment.Center) {
                EtchedDot(isVisible = { reveal.isDotVisible })
            }
        }
    }
}

/** Between [height] at a [growth] of 0 and the height of the content at 1. */
private fun Modifier.growingFrom(height: Dp, growth: () -> Float) = layout { measurable, constraints ->
    val placeable = measurable.measure(constraints)
    layout(placeable.width, lerp(height.roundToPx(), placeable.height, growth())) {
        placeable.place(0, 0)
    }
}

/**
 * [text] up to where someone typing it would be at [progress], from 0 to 1, with the last character
 * just fading in. The rest is transparent but there, so lines break where they will in the end.
 */
private fun typed(text: String, progress: Float): AnnotatedString {
    if (progress >= 1f) return AnnotatedString(text)
    // A character can be a pair of two chars, which must not be split.
    val starts = text.indices.filterNot { text[it].isLowSurrogate() }
    val typed = progress * starts.size
    return buildAnnotatedString {
        append(text)
        starts.forEachIndexed { index, start ->
            val alpha = (typed - index).coerceIn(0f, 1f)
            val end = starts.getOrElse(index + 1) { text.length }
            if (alpha < 1f) addStyle(SpanStyle(Color.White.copy(alpha = alpha)), start, end)
        }
    }
}

@Composable
private fun EtchedDot(isVisible: () -> Boolean, modifier: Modifier = Modifier) {
    Spacer(
        modifier
            .etched(scale = DOT_SIZE)
            .padding(DOT_SIZE / 4)
            .size(DOT_SIZE)
            .drawBehind { if (isVisible()) drawCircle(Color.White) },
    )
}

@Composable
private fun PhraseInput(
    text: String,
    onTextChange: (String) -> Unit,
    enabled: Boolean,
    contentAlpha: () -> Float,
    modifier: Modifier = Modifier,
) {
    val fontSize = 20.sp
    BasicTextField(
        value = text,
        onValueChange = onTextChange,
        modifier = modifier,
        enabled = enabled,
        // Etching only uses the alpha. The color is seen where there are no shaders.
        textStyle = TextStyle(color = Color.White, fontSize = fontSize, fontWeight = FontWeight.Bold),
        // Autocorrect turns transliterated words into English ones.
        keyboardOptions = KeyboardOptions(autoCorrectEnabled = false),
        singleLine = true,
        cursorBrush = SolidColor(Color.White),
        decorationBox = { field ->
            Box(
                modifier = Modifier
                    .graphicsLayer { alpha = contentAlpha() }
                    .padding(horizontal = 22.dp),
                contentAlignment = Alignment.CenterStart,
            ) {
                if (text.isEmpty()) {
                    EtchedText(
                        text = stringResource(Res.string.screen1_input_hint),
                        fontSize = fontSize,
                        modifier = Modifier.alpha(0.5f),
                    )
                }
                // The padding matches EtchedText and keeps the cursor off the edge of the mask.
                Box(Modifier.etched(scale = 20.dp, live = true).padding(2.4.dp)) { field() }
            }
        },
    )
}

@Preview
@Composable
private fun Screen1ContentPreview() {
    val translation = Translation(
        id = 1,
        sourceText = "arigatou",
        targetLanguage = "en",
        phrase = "ありがとう",
        translation = "Thank you",
        words = emptyList(),
        explanation = "",
        createdAt = Instant.fromEpochMilliseconds(0),
    )
    MaterialTheme {
        GlassScene(rememberLightState()) {
            Screen1Content(
                state = Screen1State(text = "shibuya des", translations = listOf(translation)),
                onAction = {},
            )
        }
    }
}
