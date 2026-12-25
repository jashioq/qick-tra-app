package com.jan.quicktra.presentation.main.worddetails

import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.sp
import com.jan.quicktra.domain.model.TranslatedWord
import com.jan.quicktra.presentation.main.DetailsLayout
import com.jan.quicktra.presentation.main.DetailsPlate
import com.jan.quicktra.ui.glass.FrostedBackground
import com.jan.quicktra.ui.glass.GlassScene
import com.jan.quicktra.ui.glass.rememberLightState

@Composable
fun WordDetailsContent(
    state: WordDetailsState,
    onAction: (WordDetailsAction) -> Unit,
    modifier: Modifier = Modifier,
) {
    DetailsLayout(onBack = { onAction(WordDetailsAction.BackClicked) }, modifier = modifier) {
        state.word?.let {
            DetailsPlate(it.word, fontSize = 32.sp)
            // The same again for a language in Latin script.
            if (!it.reading.equals(it.word, ignoreCase = true)) DetailsPlate(it.reading, fontSize = 18.sp)
            DetailsPlate(it.meaning, fontSize = 24.sp)
            DetailsPlate(it.explanation, fontSize = 18.sp)
        }
    }
}

@Preview
@Composable
private fun WordDetailsContentPreview() {
    val word = TranslatedWord(
        word = "駅",
        reading = "eki",
        meaning = "station",
        explanation = "A place where trains stop.",
    )
    MaterialTheme {
        GlassScene(rememberLightState()) {
            FrostedBackground()
            WordDetailsContent(state = WordDetailsState(word), onAction = {})
        }
    }
}
