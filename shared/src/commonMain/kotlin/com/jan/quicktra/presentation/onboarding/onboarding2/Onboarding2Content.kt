package com.jan.quicktra.presentation.onboarding.onboarding2

import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.sp
import com.jan.quicktra.domain.model.Language
import com.jan.quicktra.presentation.main.LanguagePlate
import com.jan.quicktra.presentation.main.nameInAppLanguage
import com.jan.quicktra.presentation.onboarding.OnboardingLayout
import com.jan.quicktra.presentation.onboarding.OnboardingText
import com.jan.quicktra.ui.glass.FrostedBackground
import com.jan.quicktra.ui.glass.GlassScene
import com.jan.quicktra.ui.glass.rememberLightState
import org.jetbrains.compose.resources.stringResource
import quicktra.shared.generated.resources.Res
import quicktra.shared.generated.resources.onboarding2_finish
import quicktra.shared.generated.resources.onboarding2_save_error
import quicktra.shared.generated.resources.onboarding2_title

/** Asks for the language to translate into. */
@Composable
fun Onboarding2Content(
    state: Onboarding2State,
    onAction: (Onboarding2Action) -> Unit,
    modifier: Modifier = Modifier,
) {
    OnboardingLayout(
        title = stringResource(Res.string.onboarding2_title),
        button = stringResource(Res.string.onboarding2_finish),
        onButtonClick = { onAction(Onboarding2Action.FinishClicked) },
        modifier = modifier,
    ) {
        Language.entries.forEach { language ->
            val isSelected = language == state.language
            LanguagePlate(
                name = stringResource(language.nameInAppLanguage),
                onClick = { onAction(Onboarding2Action.LanguageClicked(language)) },
                modifier = Modifier.semantics { selected = isSelected },
                isChecked = isSelected,
            )
        }
        when (state.error) {
            Onboarding2Error.SaveFailed ->
                OnboardingText(stringResource(Res.string.onboarding2_save_error), fontSize = 18.sp)

            null -> Unit
        }
    }
}

@Preview
@Composable
private fun Onboarding2ContentPreview() {
    MaterialTheme {
        GlassScene(rememberLightState()) {
            FrostedBackground()
            Onboarding2Content(
                state = Onboarding2State(Language.English, error = Onboarding2Error.SaveFailed),
                onAction = {},
            )
        }
    }
}
