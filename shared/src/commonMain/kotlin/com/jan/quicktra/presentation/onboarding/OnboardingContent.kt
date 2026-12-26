package com.jan.quicktra.presentation.onboarding

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.sp
import com.jan.quicktra.domain.model.Language
import com.jan.quicktra.presentation.main.BAR_FONT_SIZE
import com.jan.quicktra.presentation.main.BAR_GAP
import com.jan.quicktra.presentation.main.BAR_HEIGHT
import com.jan.quicktra.presentation.main.EDGE_PADDING
import com.jan.quicktra.presentation.main.LanguagePlate
import com.jan.quicktra.presentation.main.PLATE_GAP
import com.jan.quicktra.presentation.main.SIDE_PADDING
import com.jan.quicktra.presentation.main.nameInAppLanguage
import com.jan.quicktra.ui.glass.EtchStyle
import com.jan.quicktra.ui.glass.EtchedText
import com.jan.quicktra.ui.glass.FrostedBackground
import com.jan.quicktra.ui.glass.GlassButton
import com.jan.quicktra.ui.glass.GlassScene
import com.jan.quicktra.ui.glass.LocalGlassScene
import com.jan.quicktra.ui.glass.rememberLightState
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import org.jetbrains.compose.resources.stringResource
import quicktra.shared.generated.resources.Res
import quicktra.shared.generated.resources.onboarding_finish
import quicktra.shared.generated.resources.onboarding_language
import quicktra.shared.generated.resources.onboarding_save_error
import quicktra.shared.generated.resources.onboarding_title
import quicktra.shared.generated.resources.onboarding_title_heard

private const val HEADLINE_TURN_MILLIS = 1_600

/**
 * Shows what the app is for, and asks for the language to translate into. The phrases are the background
 * of it all. Unlike in the rest of the app, the text is neither etched nor on a plate: only what can be
 * clicked is made of glass.
 */
@Composable
fun OnboardingContent(
    state: OnboardingState,
    onAction: (OnboardingAction) -> Unit,
    modifier: Modifier = Modifier,
) {
    val turning = rememberHeadlineTurning()
    var headlineHeight by remember { mutableIntStateOf(0) }
    var choiceHeight by remember { mutableIntStateOf(0) }
    BoxWithConstraints(modifier.fillMaxSize()) {
        PhraseShowcase(
            height = maxHeight,
            clearTop = { headlineHeight },
            clearBottom = { constraints.maxHeight - choiceHeight },
        )
        Column {
            Headline(
                text = stringResource(Res.string.onboarding_title),
                heard = stringResource(Res.string.onboarding_title_heard),
                turned = { turning.value },
                modifier = Modifier
                    .onSizeChanged { headlineHeight = it.height }
                    .windowInsetsPadding(
                        WindowInsets.safeDrawing.only(WindowInsetsSides.Top + WindowInsetsSides.Horizontal),
                    )
                    .padding(horizontal = SIDE_PADDING, vertical = EDGE_PADDING),
            )
            // At the bottom, where the thumb is. If the screen is too low for all of it, it scrolls.
            Column(
                modifier = Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.Bottom,
            ) {
                LanguageChoice(state, onAction, Modifier.onSizeChanged { choiceHeight = it.height })
            }
        }
    }
}

@Composable
private fun LanguageChoice(
    state: OnboardingState,
    onAction: (OnboardingAction) -> Unit,
    modifier: Modifier = Modifier,
) = Column(
    modifier = modifier
        .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Bottom + WindowInsetsSides.Horizontal))
        .padding(horizontal = SIDE_PADDING, vertical = EDGE_PADDING),
    verticalArrangement = Arrangement.spacedBy(PLATE_GAP),
) {
    PlainText(stringResource(Res.string.onboarding_language))
    Language.entries.forEach { language ->
        val isSelected = language == state.language
        LanguagePlate(
            name = stringResource(language.nameInAppLanguage),
            onClick = { onAction(OnboardingAction.LanguageClicked(language)) },
            modifier = Modifier.semantics { selected = isSelected },
            isChecked = isSelected,
        )
    }
    when (state.error) {
        OnboardingError.SaveFailed -> PlainText(stringResource(Res.string.onboarding_save_error))
        null -> Unit
    }
    // Together with the gaps around it as much as below the bar of the main screens.
    Spacer(Modifier.height(BAR_GAP - PLATE_GAP * 2))
    GlassButton(
        onClick = { onAction(OnboardingAction.FinishClicked) },
        modifier = Modifier.fillMaxWidth().heightIn(min = BAR_HEIGHT),
        cornerRadius = BAR_HEIGHT / 2,
    ) {
        EtchedText(stringResource(Res.string.onboarding_finish), BAR_FONT_SIZE, style = EtchStyle(glows = true))
    }
}

@Composable
private fun PlainText(text: String) =
    Text(text = text, color = Color.White, fontSize = 20.sp, fontWeight = FontWeight.SemiBold)

/** Goes from 0 to 1 when the light leaves the top. Once it is there, it stays. */
@Composable
private fun rememberHeadlineTurning(): State<Float> {
    val scene = LocalGlassScene.current
    var isDone by rememberSaveable { mutableStateOf(false) }
    val turned = remember { Animatable(if (isDone) 1f else 0f) }
    LaunchedEffect(scene) {
        if (isDone) return@LaunchedEffect
        // The app starts in the dark.
        snapshotFlow { scene.isLit }.first { it }
        delay(ONBOARDING_LIGHT_START_MILLIS)
        turned.animateTo(1f, tween(HEADLINE_TURN_MILLIS, easing = LinearEasing))
        isDone = true
    }
    return turned.asState()
}

@Preview
@Composable
private fun OnboardingContentPreview() {
    MaterialTheme {
        GlassScene(rememberLightState()) {
            FrostedBackground()
            OnboardingContent(
                state = OnboardingState(Language.English, error = OnboardingError.SaveFailed),
                onAction = {},
            )
        }
    }
}
