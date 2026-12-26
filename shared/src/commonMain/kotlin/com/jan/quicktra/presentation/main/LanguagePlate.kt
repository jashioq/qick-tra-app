package com.jan.quicktra.presentation.main

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import com.jan.quicktra.ui.glass.EtchStyle
import com.jan.quicktra.ui.glass.EtchedText
import com.jan.quicktra.ui.glass.GlassButton

/** The [name] of a language that can be chosen or changed, as high as the bar. It glows if it [isSelected]. */
@Composable
internal fun LanguagePlate(
    name: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    isSelected: Boolean = false,
) {
    GlassButton(
        onClick = { onClick() },
        modifier = modifier.semantics { selected = isSelected }.fillMaxWidth().heightIn(min = BAR_HEIGHT),
        cornerRadius = BAR_HEIGHT / 2,
    ) {
        EtchedText(
            text = name,
            fontSize = BAR_FONT_SIZE,
            modifier = Modifier.fillMaxWidth().padding(horizontal = BAR_TEXT_PADDING),
            style = EtchStyle(glows = isSelected),
        )
    }
}
