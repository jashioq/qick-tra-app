package com.jan.quicktra.presentation.main.details

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.jan.quicktra.domain.model.Translation
import com.jan.quicktra.ui.glass.EtchStyle
import com.jan.quicktra.ui.glass.EtchedIcon
import com.jan.quicktra.ui.glass.EtchedText
import com.jan.quicktra.ui.glass.FrostedBackground
import com.jan.quicktra.ui.glass.GlassButton
import com.jan.quicktra.ui.glass.GlassIcons
import com.jan.quicktra.ui.glass.GlassScene
import com.jan.quicktra.ui.glass.glassPlate
import com.jan.quicktra.ui.glass.rememberLightState
import kotlin.time.Instant
import org.jetbrains.compose.resources.stringResource
import quicktra.shared.generated.resources.Res
import quicktra.shared.generated.resources.details_back
import quicktra.shared.generated.resources.details_delete
import quicktra.shared.generated.resources.details_delete_error

// The same as on Screen1, so that plates line up while one screen follows the other.
private val BUTTON_SIZE = 56.dp
private val ICON_SIZE = 30.dp
private val PLATE_GAP = 12.dp
private val BUTTON_GAP = 28.dp
private val SIDE_PADDING = 24.dp
private val EDGE_PADDING = 16.dp

// Like what is typed into the bar of Screen1.
private val GLOWING = EtchStyle(emission = 1f)

@Composable
fun DetailsContent(
    state: DetailsState,
    onAction: (DetailsAction) -> Unit,
    modifier: Modifier = Modifier,
) {
    Box(modifier.fillMaxSize()) {
        // The insets are inside the scrolling part, so it can be seen under the system bars.
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(horizontal = SIDE_PADDING, vertical = EDGE_PADDING)
                .padding(top = BUTTON_SIZE + BUTTON_GAP),
            verticalArrangement = Arrangement.spacedBy(PLATE_GAP),
        ) {
            when (state.error) {
                DetailsError.DeleteFailed ->
                    TextPlate(stringResource(Res.string.details_delete_error), fontSize = 18.sp)

                null -> Unit
            }
            state.translation?.let {
                TextPlate(it.phrase, fontSize = 32.sp)
                TextPlate(it.translation, fontSize = 24.sp)
                TextPlate(it.explanation, fontSize = 18.sp)
            }
        }
        // Stay in place, above the plates that scroll under them.
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(horizontal = SIDE_PADDING, vertical = EDGE_PADDING),
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            IconButton(GlassIcons.Back, stringResource(Res.string.details_back)) {
                onAction(DetailsAction.BackClicked)
            }
            IconButton(GlassIcons.Cross, stringResource(Res.string.details_delete)) {
                onAction(DetailsAction.DeleteClicked)
            }
        }
    }
}

@Composable
private fun IconButton(icon: ImageVector, contentDescription: String, onClick: () -> Unit) {
    GlassButton(onClick = { onClick() }, modifier = Modifier.size(BUTTON_SIZE)) {
        EtchedIcon(icon, size = ICON_SIZE, contentDescription = contentDescription)
    }
}

/** Nothing at all if there is no [text]: the service may leave parts of its answer empty. */
@Composable
private fun TextPlate(text: String, fontSize: TextUnit) {
    if (text.isBlank()) return
    EtchedText(
        text = text,
        fontSize = fontSize,
        modifier = Modifier
            .fillMaxWidth()
            .glassPlate(cornerRadius = BUTTON_SIZE / 2)
            .padding(horizontal = SIDE_PADDING, vertical = 16.dp),
        style = GLOWING,
    )
}

@Preview
@Composable
private fun DetailsContentPreview() {
    val translation = Translation(
        id = 1,
        sourceText = "arigatou",
        targetLanguage = "en",
        phrase = "ありがとう",
        translation = "Thank you",
        words = emptyList(),
        explanation = "A casual way to say thanks, for friends and family.",
        createdAt = Instant.fromEpochMilliseconds(0),
    )
    MaterialTheme {
        GlassScene(rememberLightState()) {
            FrostedBackground()
            DetailsContent(state = DetailsState(translation), onAction = {})
        }
    }
}
