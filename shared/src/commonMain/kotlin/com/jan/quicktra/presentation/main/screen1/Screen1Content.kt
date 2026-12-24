package com.jan.quicktra.presentation.main.screen1

import androidx.compose.animation.core.EaseInOut
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.calculateEndPadding
import androidx.compose.foundation.layout.calculateStartPadding
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.lerp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.util.lerp
import com.jan.quicktra.domain.model.Translation
import com.jan.quicktra.ui.glass.EtchStyle
import com.jan.quicktra.ui.glass.EtchedIcon
import com.jan.quicktra.ui.glass.EtchedText
import com.jan.quicktra.ui.glass.FrostedBackground
import com.jan.quicktra.ui.glass.GlassIcons
import com.jan.quicktra.ui.glass.GlassScene
import com.jan.quicktra.ui.glass.LivelyEffect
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
private val BAR_GAP = 28.dp
private val SIDE_PADDING = 24.dp
private val EDGE_PADDING = 16.dp
private val ICON_SIZE = 34.dp
private const val ERROR_MILLIS = 500

// Of the hint, and of the button while it can't be clicked.
private const val DIM_GLOW = 0.3f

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

    // Melting plates and appearing text change in place.
    LivelyEffect(state.isBusy || animation.isMelting)

    val focusManager = LocalFocusManager.current
    Box(
        modifier
            .fillMaxSize()
            // Closes the keyboard. Whatever handles a tap itself keeps it from getting here.
            .pointerInput(focusManager) { detectTapGestures { focusManager.clearFocus() } },
    ) {
        BarAndTranslations(state, animation, listState, onAction)
    }
}

/**
 * One list over the whole screen, with the bar as its first item. The insets are part of its
 * content, so it can be seen under the system bars while it scrolls.
 */
@Composable
private fun BarAndTranslations(
    state: Screen1State,
    animation: Screen1Animation,
    listState: LazyListState,
    onAction: (Screen1Action) -> Unit,
) {
    val focusManager = LocalFocusManager.current
    val showsNew = animation.showsNewTranslation
    // Until the bar has become one plate, there is no place for the new translation.
    val translations = state.translations.filter { showsNew || it.id != state.newTranslationId }

    val insets = WindowInsets.safeDrawing.asPaddingValues()
    val direction = LocalLayoutDirection.current
    val top = insets.calculateTopPadding() + EDGE_PADDING

    LazyColumn(
        state = listState,
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(
            start = insets.calculateStartPadding(direction) + SIDE_PADDING,
            top = top,
            end = insets.calculateEndPadding(direction) + SIDE_PADDING,
            // The last item brings a gap of its own.
            bottom = insets.calculateBottomPadding() + EDGE_PADDING - PLATE_GAP,
        ),
        userScrollEnabled = !state.isBusy,
    ) {
        // The key keeps the list at the bar when the new translation comes in below it.
        item(key = "bar") {
            Column(Modifier.slidingIn(from = top, gap = BAR_GAP) { animation.barPosition }) {
                TranslateBar(state, animation, onAction)
                ErrorPlate(state.error)
            }
        }
        items(translations, key = { it.id }) { translation ->
            val reveal = animation.takeIf { translation.id == state.newTranslationId }
            TextPlate(
                text = translation.phrase,
                fontSize = 26.sp,
                // Not while the list is being rearranged.
                enabled = !state.isBusy,
                onClick = {
                    // Closes the keyboard, which would stay open over the next screen.
                    focusManager.clearFocus()
                    onAction(Screen1Action.TranslationClicked(translation.id))
                },
                // At first it is in the place of the bar, with the gap of the bar.
                modifier = Modifier.gapBelow { lerp(BAR_GAP, PLATE_GAP, reveal?.growth ?: 1f) },
                reveal = reveal,
            )
        }
    }
}

/**
 * Moves the bar with [position]. At 1 it is in its place, with a [gap] below it. At 0 it is above
 * the screen, which is [from] further up, and takes no space, so what follows is in its place. The
 * bar always has the longer way, so the two never touch.
 */
private fun Modifier.slidingIn(from: Dp, gap: Dp, position: () -> Float) =
    layout { measurable, constraints ->
        val placeable = measurable.measure(constraints)
        val height = lerp(0, placeable.height + gap.roundToPx(), position())
        layout(placeable.width, height) {
            placeable.place(0, lerp(-from.roundToPx() - placeable.height, 0, position()))
        }
    }

private fun Modifier.gapBelow(gap: () -> Dp) = layout { measurable, constraints ->
    val placeable = measurable.measure(constraints)
    layout(placeable.width, placeable.height + gap().roundToPx()) { placeable.place(0, 0) }
}

/** The input and the button. They melt into one plate while the translation is being made. */
@Composable
private fun TranslateBar(
    state: Screen1State,
    animation: Screen1Animation,
    onAction: (Screen1Action) -> Unit,
) {
    // Lights up once there is something to translate.
    val iconGlow by animateFloatAsState(if (state.text.isNotBlank()) 1f else DIM_GLOW)
    // Gone by the time the two plates have met.
    val contentAlpha = { (1f - 2f * animation.melt).coerceAtLeast(0f) }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(BAR_HEIGHT)
            .meltingPlates(gap = PLATE_GAP, melt = { animation.melt })
            // A tap on the bar that hits nothing in it leaves the keyboard open.
            .pointerInput(Unit) { detectTapGestures {} },
        contentAlignment = Alignment.Center,
    ) {
        Row(horizontalArrangement = Arrangement.spacedBy(PLATE_GAP)) {
            PhraseInput(
                text = state.text,
                onTextChange = { onAction(Screen1Action.TextChanged(it)) },
                onFocusChange = { onAction(Screen1Action.InputFocusChanged(it)) },
                isFocused = state.isInputFocused,
                enabled = !state.isBusy,
                contentAlpha = contentAlpha,
                modifier = Modifier.weight(1f).fillMaxHeight(),
            )
            Box(
                modifier = Modifier
                    .size(BAR_HEIGHT)
                    .glassClickable(enabled = state.canTranslate) {
                        onAction(Screen1Action.TranslateClicked)
                    },
                contentAlignment = Alignment.Center,
            ) {
                EtchedIcon(
                    icon = GlassIcons.Play,
                    size = ICON_SIZE,
                    // The layer cuts off what is outside it, so the glow needs room in it.
                    modifier = Modifier
                        .graphicsLayer { alpha = contentAlpha() }
                        .padding((BAR_HEIGHT - ICON_SIZE * 1.24f) / 2),
                    contentDescription = stringResource(Res.string.screen1_translate),
                    style = EtchStyle(emission = iconGlow),
                )
            }
        }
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

/**
 * A plate as wide as the screen allows and as high as its etched [text] needs. It can be clicked.
 *
 * @param reveal lets it start out like the melted bar, and take in the text from there.
 */
@Composable
private fun TextPlate(
    text: String,
    fontSize: TextUnit,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    reveal: Screen1Animation? = null,
) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .glassPlate(cornerRadius = BAR_HEIGHT / 2)
            .glassClickable(enabled) { onClick() }
            .growingFrom(BAR_HEIGHT) { reveal?.growth ?: 1f },
    ) {
        EtchedText(
            text = typed(text, progress = reveal?.typed ?: 1f),
            fontSize = fontSize,
            modifier = Modifier.padding(horizontal = SIDE_PADDING, vertical = 16.dp),
        )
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
private fun PhraseInput(
    text: String,
    onTextChange: (String) -> Unit,
    onFocusChange: (Boolean) -> Unit,
    isFocused: Boolean,
    enabled: Boolean,
    contentAlpha: () -> Float,
    modifier: Modifier = Modifier,
) {
    val fontSize = 20.sp
    val focusManager = LocalFocusManager.current
    BasicTextField(
        value = text,
        onValueChange = onTextChange,
        modifier = modifier.onFocusChanged { onFocusChange(it.isFocused) },
        enabled = enabled,
        // Etching only uses the alpha. The color is seen where there are no shaders.
        textStyle = TextStyle(color = Color.White, fontSize = fontSize, fontWeight = FontWeight.Bold),
        // Autocorrect turns transliterated words into English ones.
        keyboardOptions = KeyboardOptions(
            autoCorrectEnabled = false,
            imeAction = ImeAction.Done,
        ),
        // On its own, it would close the keyboard and leave the focus here.
        keyboardActions = KeyboardActions(onDone = { focusManager.clearFocus() }),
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
                        style = EtchStyle(emission = DIM_GLOW),
                    )
                }
                // The padding matches EtchedText and keeps the cursor off the edge of the mask.
                val etching = Modifier.etched(
                    scale = 20.dp,
                    style = EtchStyle(emission = 1f),
                    contentKey = text,
                    // The cursor blinks and can be moved.
                    live = isFocused,
                )
                Box(etching.padding(2.4.dp)) { field() }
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
            FrostedBackground()
            Screen1Content(
                state = Screen1State(text = "shibuya des", translations = listOf(translation)),
                onAction = {},
            )
        }
    }
}
