package com.jan.quicktra.presentation.main.details

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.heightIn
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.sp
import com.jan.quicktra.domain.model.Translation
import com.jan.quicktra.presentation.main.BAR_HEIGHT
import com.jan.quicktra.presentation.main.DetailsButton
import com.jan.quicktra.presentation.main.DetailsLayout
import com.jan.quicktra.presentation.main.DetailsPlate
import com.jan.quicktra.presentation.main.PLATE_GAP
import com.jan.quicktra.ui.glass.EtchStyle
import com.jan.quicktra.ui.glass.EtchedText
import com.jan.quicktra.ui.glass.FrostedBackground
import com.jan.quicktra.ui.glass.GlassBottomSheet
import com.jan.quicktra.ui.glass.GlassButton
import com.jan.quicktra.ui.glass.GlassIcons
import com.jan.quicktra.ui.glass.GlassScene
import com.jan.quicktra.ui.glass.rememberLightState
import kotlin.time.Instant
import org.jetbrains.compose.resources.stringResource
import quicktra.shared.generated.resources.Res
import quicktra.shared.generated.resources.details_delete
import quicktra.shared.generated.resources.details_delete_cancel
import quicktra.shared.generated.resources.details_delete_error
import quicktra.shared.generated.resources.details_delete_title

@Composable
fun DetailsContent(
    state: DetailsState,
    onAction: (DetailsAction) -> Unit,
    modifier: Modifier = Modifier,
) {
    DetailsLayout(
        onBack = { onAction(DetailsAction.BackClicked) },
        modifier = modifier,
        buttons = {
            DetailsButton(GlassIcons.Cross, stringResource(Res.string.details_delete)) {
                onAction(DetailsAction.DeleteClicked)
            }
        },
    ) {
        state.translation?.let {
            DetailsPlate(it.phrase, fontSize = 32.sp)
            DetailsPlate(it.translation, fontSize = 24.sp)
            DetailsPlate(it.explanation, fontSize = 18.sp)
        }
    }

    GlassBottomSheet(
        isOpen = state.isConfirmingDelete,
        onDismiss = { onAction(DetailsAction.DeleteDismissed) },
    ) {
        DeleteConfirmation(state, onAction)
    }
}

@Composable
private fun DeleteConfirmation(state: DetailsState, onAction: (DetailsAction) -> Unit) {
    DetailsPlate(stringResource(Res.string.details_delete_title), fontSize = 24.sp)
    when (state.error) {
        DetailsError.DeleteFailed ->
            DetailsPlate(stringResource(Res.string.details_delete_error), fontSize = 18.sp)

        null -> Unit
    }
    Row(horizontalArrangement = Arrangement.spacedBy(PLATE_GAP)) {
        ConfirmationButton(stringResource(Res.string.details_delete_cancel)) {
            onAction(DetailsAction.DeleteDismissed)
        }
        ConfirmationButton(stringResource(Res.string.details_delete)) {
            onAction(DetailsAction.DeleteConfirmed)
        }
    }
}

@Composable
private fun RowScope.ConfirmationButton(text: String, onClick: () -> Unit) {
    GlassButton(onClick = { onClick() }, modifier = Modifier.weight(1f).heightIn(min = BAR_HEIGHT)) {
        EtchedText(text, fontSize = 20.sp, style = EtchStyle(glows = true))
    }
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
