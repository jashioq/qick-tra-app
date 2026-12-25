package com.jan.quicktra.ui.glass

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.runtime.Composable
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.launch

private val FONT_SIZE = 20.sp

// Of the hint. Much less than the text.
private const val HINT_GLOW = 0.3f

/**
 * A single line of glowing text to type into, [etched] into the glass. It brings no plate. The key of
 * the keyboard at [imeAction] closes it.
 *
 * @param isFocused what [onFocusChange] has last reported.
 * @param contentAlpha of the text, the hint and the cursor. Only read while drawing.
 */
@Composable
internal fun EtchedTextField(
    text: String,
    onTextChange: (String) -> Unit,
    onFocusChange: (Boolean) -> Unit,
    isFocused: Boolean,
    hint: String,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    imeAction: ImeAction = ImeAction.Done,
    contentAlpha: () -> Float = { 1f },
) {
    val focusManager = LocalFocusManager.current
    val scene = LocalGlassScene.current
    val coroutineScope = rememberCoroutineScope()
    BasicTextField(
        value = text,
        onValueChange = {
            // First, so that what the text sets off starts at the full frame rate. Undispatched, so
            // that it can't be canceled between the two counts.
            coroutineScope.launch(start = CoroutineStart.UNDISPATCHED) { scene.respond() }
            onTextChange(it)
        },
        modifier = modifier.onFocusChanged { onFocusChange(it.isFocused) },
        enabled = enabled,
        // Etching only uses the alpha. The color is seen where there are no shaders.
        textStyle = TextStyle(color = Color.White, fontSize = FONT_SIZE, fontWeight = FontWeight.Bold),
        // Autocorrect turns transliterated words into English ones.
        keyboardOptions = KeyboardOptions(autoCorrectEnabled = false, imeAction = imeAction),
        // On its own, it would close the keyboard and leave the focus here.
        keyboardActions = KeyboardActions(onAny = { focusManager.clearFocus() }),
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
                    EtchedText(hint, FONT_SIZE, style = EtchStyle(emission = HINT_GLOW))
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
