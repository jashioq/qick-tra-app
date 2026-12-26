package com.jan.quicktra.presentation.update

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import com.jan.quicktra.presentation.main.BAR_FONT_SIZE
import com.jan.quicktra.presentation.main.BAR_GAP
import com.jan.quicktra.presentation.main.BAR_HEIGHT
import com.jan.quicktra.presentation.main.EDGE_PADDING
import com.jan.quicktra.presentation.main.PLATE_GAP
import com.jan.quicktra.presentation.main.SIDE_PADDING
import com.jan.quicktra.presentation.onboarding.PlainHeadline
import com.jan.quicktra.presentation.onboarding.PlainText
import com.jan.quicktra.ui.glass.EtchStyle
import com.jan.quicktra.ui.glass.EtchedText
import com.jan.quicktra.ui.glass.FrostedBackground
import com.jan.quicktra.ui.glass.GlassButton
import com.jan.quicktra.ui.glass.GlassScene
import com.jan.quicktra.ui.glass.rememberLightState
import org.jetbrains.compose.resources.stringResource
import quicktra.shared.generated.resources.Res
import quicktra.shared.generated.resources.update_button
import quicktra.shared.generated.resources.update_later
import quicktra.shared.generated.resources.update_text
import quicktra.shared.generated.resources.update_title

/** @param onLaterClick null if there is no such button. */
@Composable
fun UpdateContent(
    header: String,
    details: String,
    onUpdateClick: () -> Unit,
    onLaterClick: (() -> Unit)?,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .padding(horizontal = SIDE_PADDING, vertical = EDGE_PADDING),
        verticalArrangement = Arrangement.spacedBy(BAR_GAP),
    ) {
        // Like in the onboarding. If the screen is too low for all of it, it scrolls. The buttons always stay.
        Column(
            modifier = Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(EDGE_PADDING),
        ) {
            PlainHeadline(header)
            PlainText(details)
        }
        Row(horizontalArrangement = Arrangement.spacedBy(PLATE_GAP)) {
            if (onLaterClick != null) UpdateButton(stringResource(Res.string.update_later), onLaterClick)
            UpdateButton(stringResource(Res.string.update_button), onUpdateClick)
        }
    }
}

@Composable
private fun RowScope.UpdateButton(text: String, onClick: () -> Unit) {
    GlassButton(
        onClick = { onClick() },
        modifier = Modifier.weight(1f).heightIn(min = BAR_HEIGHT),
        cornerRadius = BAR_HEIGHT / 2,
    ) {
        EtchedText(text, BAR_FONT_SIZE, style = EtchStyle(glows = true))
    }
}

@Preview
@Composable
private fun UpdateContentPreview() {
    MaterialTheme {
        GlassScene(rememberLightState()) {
            FrostedBackground()
            UpdateContent(
                header = stringResource(Res.string.update_title),
                details = stringResource(Res.string.update_text),
                onUpdateClick = {},
                onLaterClick = {},
            )
        }
    }
}
