package com.jan.quicktra.presentation.main.words

import androidx.compose.animation.core.EaseInOut
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyItemScope
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.jan.quicktra.domain.model.TranslatedWord
import com.jan.quicktra.presentation.main.BAR_GAP
import com.jan.quicktra.presentation.main.BAR_HEIGHT
import com.jan.quicktra.presentation.main.DIM_GLOW
import com.jan.quicktra.presentation.main.PLATE_GAP
import com.jan.quicktra.presentation.main.SIDE_PADDING
import com.jan.quicktra.presentation.main.TEXT_PADDING
import com.jan.quicktra.presentation.main.listPadding
import com.jan.quicktra.ui.glass.EtchStyle
import com.jan.quicktra.ui.glass.EtchedIcon
import com.jan.quicktra.ui.glass.EtchedText
import com.jan.quicktra.ui.glass.EtchedTextField
import com.jan.quicktra.ui.glass.FrostedBackground
import com.jan.quicktra.ui.glass.GlassButton
import com.jan.quicktra.ui.glass.GlassIcons
import com.jan.quicktra.ui.glass.GlassScene
import com.jan.quicktra.ui.glass.glassClickable
import com.jan.quicktra.ui.glass.glassPlate
import com.jan.quicktra.ui.glass.rememberLightState
import org.jetbrains.compose.resources.stringResource
import quicktra.shared.generated.resources.Res
import quicktra.shared.generated.resources.words_search
import quicktra.shared.generated.resources.words_search_hint

private val ICON_SIZE = 30.dp
private const val MOVE_MILLIS = 250
private const val APPEAR_MILLIS = 200

// Not a string, which could also be a word.
private const val BAR_KEY = 0

/** One list over the whole screen, with the search bar as its first item, just like Screen1. */
@Composable
fun WordsContent(
    state: WordsState,
    onAction: (WordsAction) -> Unit,
    modifier: Modifier = Modifier,
) {
    val focusManager = LocalFocusManager.current
    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            // Closes the keyboard. Whatever handles a tap itself keeps it from getting here.
            .pointerInput(focusManager) { detectTapGestures { focusManager.clearFocus() } },
        contentPadding = listPadding(),
    ) {
        // The key keeps the list at the bar while what is below it changes.
        item(key = BAR_KEY) {
            SearchBar(state, onAction, Modifier.padding(bottom = BAR_GAP))
        }
        items(state.words, key = { it.word }) { word ->
            Box(
                Modifier
                    .following(this)
                    .padding(bottom = PLATE_GAP)
                    .glassClickable {
                        // Closes the keyboard, which would stay open over the next screen.
                        focusManager.clearFocus()
                        onAction(WordsAction.WordClicked(word.word))
                    },
            ) {
                EtchedText(text = word.word, fontSize = 26.sp, modifier = Modifier.textPlate())
            }
        }
    }
}

/**
 * Keeps plates apart while the list follows the search: what doesn't match is gone at once, the rest
 * moves into place, and only then does something new appear. Two only pass each other if their order
 * changes.
 */
private fun Modifier.following(item: LazyItemScope) = with(item) {
    animateItem(
        fadeInSpec = tween(APPEAR_MILLIS, delayMillis = MOVE_MILLIS),
        placementSpec = tween(MOVE_MILLIS, easing = EaseInOut),
        fadeOutSpec = null,
    )
}

private fun Modifier.textPlate() = this
    .fillMaxWidth()
    .glassPlate(cornerRadius = BAR_HEIGHT / 2)
    .padding(horizontal = SIDE_PADDING, vertical = TEXT_PADDING)

/** The list follows what is typed, so the button only opens and closes the keyboard. */
@Composable
private fun SearchBar(
    state: WordsState,
    onAction: (WordsAction) -> Unit,
    modifier: Modifier = Modifier,
) {
    val focusManager = LocalFocusManager.current
    val focusRequester = remember { FocusRequester() }
    // Lights up once there is something to search for.
    val iconGlow by animateFloatAsState(if (state.query.isNotBlank()) 1f else DIM_GLOW)

    Row(
        modifier = modifier
            .fillMaxWidth()
            .height(BAR_HEIGHT)
            // A tap on the bar that hits nothing in it leaves the keyboard open.
            .pointerInput(Unit) { detectTapGestures {} },
        horizontalArrangement = Arrangement.spacedBy(PLATE_GAP),
    ) {
        EtchedTextField(
            text = state.query,
            onTextChange = { onAction(WordsAction.QueryChanged(it)) },
            onFocusChange = { onAction(WordsAction.InputFocusChanged(it)) },
            isFocused = state.isInputFocused,
            hint = stringResource(Res.string.words_search_hint),
            modifier = Modifier
                .weight(1f)
                .fillMaxHeight()
                .glassPlate()
                .focusRequester(focusRequester),
            imeAction = ImeAction.Search,
        )
        GlassButton(
            onClick = {
                if (state.isInputFocused) focusManager.clearFocus() else focusRequester.requestFocus()
            },
            modifier = Modifier.size(BAR_HEIGHT),
        ) {
            EtchedIcon(
                icon = GlassIcons.Search,
                size = ICON_SIZE,
                contentDescription = stringResource(Res.string.words_search),
                style = EtchStyle(emission = iconGlow),
            )
        }
    }
}

@Preview
@Composable
private fun WordsContentPreview() {
    val words = listOf("駅" to "station", "水" to "water").map { (word, meaning) ->
        TranslatedWord(word, reading = "", meaning = meaning, explanation = "")
    }
    MaterialTheme {
        GlassScene(rememberLightState()) {
            FrostedBackground()
            WordsContent(state = WordsState(words = words), onAction = {})
        }
    }
}
