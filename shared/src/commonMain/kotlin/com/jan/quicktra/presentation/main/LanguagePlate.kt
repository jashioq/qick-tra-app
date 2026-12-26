package com.jan.quicktra.presentation.main

import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.jan.quicktra.domain.model.Language
import com.jan.quicktra.ui.glass.EtchStyle
import com.jan.quicktra.ui.glass.EtchedIcon
import com.jan.quicktra.ui.glass.EtchedText
import com.jan.quicktra.ui.glass.GlassButton
import com.jan.quicktra.ui.glass.GlassIcons
import org.jetbrains.compose.resources.StringResource
import quicktra.shared.generated.resources.Res
import quicktra.shared.generated.resources.language_english
import quicktra.shared.generated.resources.language_polish

private val ICON_SIZE = 30.dp

/** The [name] of a language that can be chosen or changed, as high as the bar. */
@Composable
internal fun LanguagePlate(
    name: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    isChecked: Boolean = false,
    style: EtchStyle = EtchStyle(glows = true),
) {
    GlassButton(
        onClick = { onClick() },
        modifier = modifier.fillMaxWidth().heightIn(min = BAR_HEIGHT),
        cornerRadius = BAR_HEIGHT / 2,
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = BAR_TEXT_PADDING),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            EtchedText(name, BAR_FONT_SIZE, Modifier.weight(1f), style = style)
            if (isChecked) EtchedIcon(GlassIcons.Check, ICON_SIZE, style = style)
        }
    }
}

/** What it is called in the language that the app is in. */
internal val Language.nameInAppLanguage: StringResource
    get() = when (this) {
        Language.English -> Res.string.language_english
        Language.Polish -> Res.string.language_polish
    }
