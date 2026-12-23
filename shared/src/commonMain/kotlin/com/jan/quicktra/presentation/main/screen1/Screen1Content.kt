package com.jan.quicktra.presentation.main.screen1

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.jan.quicktra.domain.model.Translation
import com.jan.quicktra.ui.glass.EtchedIcon
import com.jan.quicktra.ui.glass.EtchedText
import com.jan.quicktra.ui.glass.FrostedBackground
import com.jan.quicktra.ui.glass.GlassButton
import com.jan.quicktra.ui.glass.GlassScene
import com.jan.quicktra.ui.glass.etched
import com.jan.quicktra.ui.glass.glassPlate
import com.jan.quicktra.ui.glass.rememberLightState
import kotlin.time.Instant
import org.jetbrains.compose.resources.stringResource
import quicktra.shared.generated.resources.Res
import quicktra.shared.generated.resources.screen1_input_hint
import quicktra.shared.generated.resources.screen1_translate
import quicktra.shared.generated.resources.screen1_translation_error

private val BAR_HEIGHT = 56.dp

@Composable
fun Screen1Content(
    state: Screen1State,
    onAction: (Screen1Action) -> Unit,
    modifier: Modifier = Modifier,
) {
    Box(modifier.fillMaxSize()) {
        FrostedBackground()
        Column(Modifier.fillMaxSize().safeDrawingPadding()) {
            Row(
                modifier = Modifier.padding(horizontal = 24.dp, vertical = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                PhraseInput(
                    text = state.text,
                    onTextChange = { onAction(Screen1Action.TextChanged(it)) },
                    modifier = Modifier.weight(1f).height(BAR_HEIGHT),
                )
                GlassButton(
                    onClick = { center -> onAction(Screen1Action.TranslateClicked(center)) },
                    modifier = Modifier.size(BAR_HEIGHT),
                    enabled = state.canTranslate,
                ) {
                    EtchedIcon(
                        icon = Screen1Icons.Play,
                        size = 34.dp,
                        modifier = Modifier.alpha(if (state.canTranslate) 1f else 0.5f),
                        contentDescription = stringResource(Res.string.screen1_translate),
                    )
                }
            }
            when (state.error) {
                Screen1Error.TranslationFailed -> TextPlate(
                    text = stringResource(Res.string.screen1_translation_error),
                    fontSize = 17.sp,
                    modifier = Modifier.padding(horizontal = 24.dp),
                )

                null -> Unit
            }
            LazyColumn(
                modifier = Modifier.weight(1f),
                contentPadding = PaddingValues(horizontal = 24.dp, vertical = 16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                // No keys: with them the list would stay on the old first item and a new
                // translation would appear out of sight, above it.
                items(state.translations) { translation ->
                    TextPlate(translation.phrase, fontSize = 26.sp)
                }
            }
        }
    }
}

/** A plate as wide as the screen allows and as high as its etched [text] needs. */
@Composable
private fun TextPlate(text: String, fontSize: TextUnit, modifier: Modifier = Modifier) {
    Box(
        modifier
            .fillMaxWidth()
            .glassPlate(cornerRadius = 28.dp)
            .padding(horizontal = 24.dp, vertical = 16.dp),
    ) {
        EtchedText(text, fontSize)
    }
}

@Composable
private fun PhraseInput(
    text: String,
    onTextChange: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val fontSize = 20.sp
    BasicTextField(
        value = text,
        onValueChange = onTextChange,
        modifier = modifier.glassPlate(),
        // Etching only uses the alpha. The color is seen where there are no shaders.
        textStyle = TextStyle(color = Color.White, fontSize = fontSize, fontWeight = FontWeight.Bold),
        // Autocorrect turns transliterated words into English ones.
        keyboardOptions = KeyboardOptions(autoCorrectEnabled = false),
        singleLine = true,
        cursorBrush = SolidColor(Color.White),
        decorationBox = { field ->
            Box(Modifier.padding(horizontal = 22.dp), contentAlignment = Alignment.CenterStart) {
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
