package com.jan.quicktra.presentation.main.details

import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.sp
import com.jan.quicktra.domain.model.Translation
import com.jan.quicktra.presentation.main.DetailsButton
import com.jan.quicktra.presentation.main.DetailsLayout
import com.jan.quicktra.presentation.main.DetailsPlate
import com.jan.quicktra.ui.glass.FrostedBackground
import com.jan.quicktra.ui.glass.GlassIcons
import com.jan.quicktra.ui.glass.GlassScene
import com.jan.quicktra.ui.glass.rememberLightState
import kotlin.time.Instant
import org.jetbrains.compose.resources.stringResource
import quicktra.shared.generated.resources.Res
import quicktra.shared.generated.resources.details_delete
import quicktra.shared.generated.resources.details_delete_error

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
        when (state.error) {
            DetailsError.DeleteFailed ->
                DetailsPlate(stringResource(Res.string.details_delete_error), fontSize = 18.sp)

            null -> Unit
        }
        state.translation?.let {
            DetailsPlate(it.phrase, fontSize = 32.sp)
            DetailsPlate(it.translation, fontSize = 24.sp)
            DetailsPlate(it.explanation, fontSize = 18.sp)
        }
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
