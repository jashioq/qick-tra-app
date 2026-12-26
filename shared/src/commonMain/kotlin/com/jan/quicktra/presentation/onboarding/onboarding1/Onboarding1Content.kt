package com.jan.quicktra.presentation.onboarding.onboarding1

import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import com.jan.quicktra.presentation.onboarding.OnboardingLayout
import com.jan.quicktra.ui.glass.FrostedBackground
import com.jan.quicktra.ui.glass.GlassScene
import com.jan.quicktra.ui.glass.rememberLightState
import org.jetbrains.compose.resources.stringResource
import quicktra.shared.generated.resources.Res
import quicktra.shared.generated.resources.onboarding1_next
import quicktra.shared.generated.resources.onboarding1_title

/** Shows what the app is for. */
@Composable
fun Onboarding1Content(
    state: Onboarding1State,
    onAction: (Onboarding1Action) -> Unit,
    modifier: Modifier = Modifier,
) {
    OnboardingLayout(
        title = stringResource(Res.string.onboarding1_title),
        button = stringResource(Res.string.onboarding1_next),
        onButtonClick = { onAction(Onboarding1Action.NextClicked) },
        modifier = modifier,
    ) {
        PhraseShowcase()
    }
}

@Preview
@Composable
private fun Onboarding1ContentPreview() {
    MaterialTheme {
        GlassScene(rememberLightState()) {
            FrostedBackground()
            Onboarding1Content(state = Onboarding1State, onAction = {})
        }
    }
}
