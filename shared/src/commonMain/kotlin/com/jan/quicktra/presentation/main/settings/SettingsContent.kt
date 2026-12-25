package com.jan.quicktra.presentation.main.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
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
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.jan.quicktra.domain.model.Language
import com.jan.quicktra.presentation.main.BAR_HEIGHT
import com.jan.quicktra.presentation.main.DetailsPlate
import com.jan.quicktra.presentation.main.PLATE_GAP
import com.jan.quicktra.presentation.main.listPadding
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
import quicktra.shared.generated.resources.language_english
import quicktra.shared.generated.resources.language_english_own
import quicktra.shared.generated.resources.language_polish
import quicktra.shared.generated.resources.language_polish_own
import quicktra.shared.generated.resources.settings_app_language
import quicktra.shared.generated.resources.settings_app_language_info
import quicktra.shared.generated.resources.settings_info
import quicktra.shared.generated.resources.settings_save_error
import quicktra.shared.generated.resources.settings_translation_language
import quicktra.shared.generated.resources.settings_translation_language_info

/** Much wider than within a setting, so that it shows what belongs together. */
private val SETTING_GAP = 44.dp

private val ICON_SIZE = 30.dp
private val FONT_SIZE = 20.sp

// Like that of the text in the search bar.
private val PLATE_PADDING = 22.dp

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
    }

    GlassBottomSheet(
        isOpen = state.isSheetOpen,
        onDismiss = { onAction(SettingsAction.SheetDismissed) },
    ) {
        when (val sheet = state.sheet) {
            is SettingsSheet.Info -> {
                DetailsPlate(stringResource(sheet.setting.title), fontSize = 24.sp)
                DetailsPlate(stringResource(sheet.setting.info), fontSize = 18.sp)
            }

            is SettingsSheet.Picker -> Languages(sheet.setting, state, onAction)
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
                    .padding(horizontal = PLATE_PADDING),
                contentAlignment = Alignment.CenterStart,
            ) {
                EtchedText(title, FONT_SIZE, style = GLOWING)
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
            onClick = { onAction(SettingsAction.SettingClicked(setting)) },
            // Only lit by the light, so that it stands back behind the name.
            style = EtchStyle(),
        )
    }
}

@Composable
private fun ColumnScope.Languages(
    setting: LanguageSetting,
    state: SettingsState,
    onAction: (SettingsAction) -> Unit,
) {
    when (state.error) {
        SettingsError.SaveFailed ->
            DetailsPlate(stringResource(Res.string.settings_save_error), fontSize = 18.sp)

        null -> Unit
    }
    Language.entries.forEach { language ->
        val isSelected = language == state.language(setting)
        LanguagePlate(
            name = stringResource(setting.nameOf(language)),
            onClick = { onAction(SettingsAction.LanguageClicked(setting, language)) },
            modifier = Modifier.semantics { selected = isSelected },
            isChecked = isSelected,
        )
    }
}

@Composable
private fun LanguagePlate(
    name: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    isChecked: Boolean = false,
    style: EtchStyle = GLOWING,
) {
    GlassButton(
        onClick = { onClick() },
        modifier = modifier.fillMaxWidth().heightIn(min = BAR_HEIGHT),
        cornerRadius = BAR_HEIGHT / 2,
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = PLATE_PADDING),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            EtchedText(name, FONT_SIZE, Modifier.weight(1f), style = style)
            if (isChecked) EtchedIcon(GlassIcons.Check, ICON_SIZE, style = style)
        }
    }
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
    }

    LanguageSetting.Translation -> when (language) {
        Language.English -> Res.string.language_english
        Language.Polish -> Res.string.language_polish
    }
}

@Preview
@Composable
private fun SettingsContentPreview() {
    MaterialTheme {
        GlassScene(rememberLightState()) {
            FrostedBackground()
            SettingsContent(
                state = SettingsState(Language.English, Language.Polish),
                onAction = {},
            )
        }
    }
}
