package com.jan.quicktra.presentation.main.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.jan.quicktra.domain.model.Language
import com.jan.quicktra.presentation.main.BAR_FONT_SIZE
import com.jan.quicktra.presentation.main.BAR_HEIGHT
import com.jan.quicktra.presentation.main.BAR_TEXT_PADDING
import com.jan.quicktra.presentation.main.DetailsPlate
import com.jan.quicktra.presentation.main.LanguagePlate
import com.jan.quicktra.presentation.main.LanguageSheet
import com.jan.quicktra.presentation.main.PLATE_GAP
import com.jan.quicktra.presentation.main.listPadding
import com.jan.quicktra.presentation.main.nameInAppLanguage
import com.jan.quicktra.ui.glass.EtchStyle
import com.jan.quicktra.ui.glass.EtchedIcon
import com.jan.quicktra.ui.glass.EtchedText
import com.jan.quicktra.ui.glass.FrostedBackground
import com.jan.quicktra.ui.glass.GlassBottomSheet
import com.jan.quicktra.ui.glass.GlassButton
import com.jan.quicktra.ui.glass.GlassIcons
import com.jan.quicktra.ui.glass.GlassScene
import com.jan.quicktra.ui.glass.glassPlate
import com.jan.quicktra.ui.glass.rememberLightState
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource
import quicktra.shared.generated.resources.Res
import quicktra.shared.generated.resources.language_english_own
import quicktra.shared.generated.resources.language_polish_own
import quicktra.shared.generated.resources.settings_app_language
import quicktra.shared.generated.resources.settings_app_language_info
import quicktra.shared.generated.resources.settings_info
import quicktra.shared.generated.resources.settings_reset_onboarding
import quicktra.shared.generated.resources.settings_save_error
import quicktra.shared.generated.resources.settings_translation_language
import quicktra.shared.generated.resources.settings_translation_language_info

/** Much wider than within a setting, so that it shows what belongs together. */
private val SETTING_GAP = 44.dp

private val ICON_SIZE = 30.dp

private val GLOWING = EtchStyle(glows = true)

@Composable
fun SettingsContent(
    state: SettingsState,
    onAction: (SettingsAction) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(listPadding()),
        verticalArrangement = Arrangement.spacedBy(SETTING_GAP),
    ) {
        LanguageSetting.entries.forEach { setting ->
            Setting(setting, state.language(setting), onAction)
        }
        if (state.canResetOnboarding) {
            GlassButton(
                onClick = { onAction(SettingsAction.ResetOnboardingClicked) },
                modifier = Modifier.fillMaxWidth().heightIn(min = BAR_HEIGHT),
                cornerRadius = BAR_HEIGHT / 2,
            ) {
                EtchedText(stringResource(Res.string.settings_reset_onboarding), BAR_FONT_SIZE, style = GLOWING)
            }
        }
    }

    val picksTranslationLanguage = state.sheet == SettingsSheet.Picker(LanguageSetting.Translation)
    LanguageSheet(
        isOpen = state.isSheetOpen && picksTranslationLanguage,
        selected = state.translationLanguage,
        onLanguageClick = { onAction(SettingsAction.LanguageClicked(LanguageSetting.Translation, it)) },
        onDismiss = { onAction(SettingsAction.SheetDismissed) },
        error = state.error?.let { stringResource(it.text) },
    )
    GlassBottomSheet(
        isOpen = state.isSheetOpen && !picksTranslationLanguage,
        onDismiss = { onAction(SettingsAction.SheetDismissed) },
    ) {
        when (val sheet = state.sheet) {
            is SettingsSheet.Info -> {
                DetailsPlate(stringResource(sheet.setting.title), fontSize = 24.sp)
                DetailsPlate(stringResource(sheet.setting.info), fontSize = 18.sp)
            }

            is SettingsSheet.Picker -> if (!picksTranslationLanguage) AppLanguages(state, onAction)
            null -> Unit
        }
    }
}

/** Its name next to a button that explains it, just like the search bar, and below what it is set to. */
@Composable
private fun Setting(
    setting: LanguageSetting,
    language: Language?,
    onAction: (SettingsAction) -> Unit,
) {
    val title = stringResource(setting.title)
    Column(verticalArrangement = Arrangement.spacedBy(PLATE_GAP)) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(PLATE_GAP),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = BAR_HEIGHT)
                    .glassPlate(cornerRadius = BAR_HEIGHT / 2)
                    .padding(horizontal = BAR_TEXT_PADDING),
                contentAlignment = Alignment.CenterStart,
            ) {
                EtchedText(title, BAR_FONT_SIZE, style = GLOWING)
            }
            GlassButton(
                onClick = { onAction(SettingsAction.InfoClicked(setting)) },
                modifier = Modifier.size(BAR_HEIGHT),
            ) {
                EtchedIcon(
                    icon = GlassIcons.Info,
                    size = ICON_SIZE,
                    contentDescription = stringResource(Res.string.settings_info, title),
                    style = GLOWING,
                )
            }
        }
        LanguagePlate(
            name = language?.let { stringResource(setting.nameOf(it)) }.orEmpty(),
            // Not selected, so only lit by the light: it stands back behind the title.
            onClick = { onAction(SettingsAction.SettingClicked(setting)) },
        )
    }
}

@Composable
private fun AppLanguages(state: SettingsState, onAction: (SettingsAction) -> Unit) {
    state.error?.let { DetailsPlate(stringResource(it.text), fontSize = 18.sp) }
    Language.appLanguages.forEach { language ->
        LanguagePlate(
            name = stringResource(LanguageSetting.App.nameOf(language)),
            onClick = { onAction(SettingsAction.LanguageClicked(LanguageSetting.App, language)) },
            isSelected = language == state.appLanguage,
        )
    }
}

private val SettingsError.text: StringResource
    get() = when (this) {
        SettingsError.SaveFailed -> Res.string.settings_save_error
    }

private val LanguageSetting.title: StringResource
    get() = when (this) {
        LanguageSetting.App -> Res.string.settings_app_language
        LanguageSetting.Translation -> Res.string.settings_translation_language
    }

private val LanguageSetting.info: StringResource
    get() = when (this) {
        LanguageSetting.App -> Res.string.settings_app_language_info
        LanguageSetting.Translation -> Res.string.settings_translation_language_info
    }

/** For the app in the language itself, so that whoever ends up in the wrong one finds theirs. */
private fun LanguageSetting.nameOf(language: Language): StringResource = when (this) {
    LanguageSetting.App -> when (language) {
        Language.English -> Res.string.language_english_own
        Language.Polish -> Res.string.language_polish_own
        // The app can't be in any other.
        else -> language.nameInAppLanguage
    }

    LanguageSetting.Translation -> language.nameInAppLanguage
}

@Preview
@Composable
private fun SettingsContentPreview() {
    MaterialTheme {
        GlassScene(rememberLightState()) {
            FrostedBackground()
            SettingsContent(
                state = SettingsState(Language.English, Language.Polish, canResetOnboarding = true),
                onAction = {},
            )
        }
    }
}
