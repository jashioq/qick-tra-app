package com.jan.quicktra.presentation.main.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.sp
import com.jan.quicktra.presentation.main.BAR_HEIGHT
import com.jan.quicktra.presentation.main.PLATE_GAP
import com.jan.quicktra.presentation.main.SIDE_PADDING
import com.jan.quicktra.presentation.main.TEXT_PADDING
import com.jan.quicktra.presentation.main.listPadding
import com.jan.quicktra.ui.glass.EtchStyle
import com.jan.quicktra.ui.glass.EtchedText
import com.jan.quicktra.ui.glass.FrostedBackground
import com.jan.quicktra.ui.glass.GlassBottomSheet
import com.jan.quicktra.ui.glass.GlassButton
import com.jan.quicktra.ui.glass.GlassScene
import com.jan.quicktra.ui.glass.glassPlate
import com.jan.quicktra.ui.glass.rememberLightState
import org.jetbrains.compose.resources.stringResource
import quicktra.shared.generated.resources.Res
import quicktra.shared.generated.resources.settings_sample_1
import quicktra.shared.generated.resources.settings_sample_2
import quicktra.shared.generated.resources.settings_sample_3
import quicktra.shared.generated.resources.settings_show_sheet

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
        verticalArrangement = Arrangement.spacedBy(PLATE_GAP),
    ) {
        GlassButton(
            onClick = { onAction(SettingsAction.ShowSheetClicked) },
            modifier = Modifier.fillMaxWidth().height(BAR_HEIGHT),
        ) {
            EtchedText(
                text = stringResource(Res.string.settings_show_sheet),
                fontSize = 20.sp,
                style = EtchStyle(emission = 1f),
            )
        }
    }

    GlassBottomSheet(
        isOpen = state.isSheetOpen,
        onDismiss = { onAction(SettingsAction.SheetDismissed) },
    ) {
        // Stand-ins until there are languages to choose from.
        SamplePlate(stringResource(Res.string.settings_sample_1))
        SamplePlate(stringResource(Res.string.settings_sample_2))
        SamplePlate(stringResource(Res.string.settings_sample_3))
    }
}

@Composable
private fun SamplePlate(text: String) {
    EtchedText(
        text = text,
        fontSize = 22.sp,
        modifier = Modifier
            .fillMaxWidth()
            .glassPlate(cornerRadius = BAR_HEIGHT / 2)
            .padding(horizontal = SIDE_PADDING, vertical = TEXT_PADDING),
    )
}

@Preview
@Composable
private fun SettingsContentPreview() {
    MaterialTheme {
        GlassScene(rememberLightState()) {
            FrostedBackground()
            SettingsContent(state = SettingsState(isSheetOpen = true), onAction = {})
        }
    }
}
