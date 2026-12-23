package com.jan.quicktra.presentation.main.screen1

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.jan.quicktra.ui.glass.EtchedIcon
import com.jan.quicktra.ui.glass.EtchedText
import com.jan.quicktra.ui.glass.FrostedBackground
import com.jan.quicktra.ui.glass.GlassButton
import com.jan.quicktra.ui.glass.GlassScene
import com.jan.quicktra.ui.glass.rememberLightState

/**
 * A showcase of glass shapes with something etched into them, on the frosted background. Each one
 * can be clicked.
 */
@Composable
fun Screen1Content(
    state: Screen1State,
    onAction: (Screen1Action) -> Unit,
    modifier: Modifier = Modifier,
) {
    @Composable
    fun Plate(
        modifier: Modifier,
        cornerRadius: Dp = Dp.Infinity,
        content: @Composable BoxScope.() -> Unit,
    ) {
        GlassButton(
            onClick = { center -> onAction(Screen1Action.PlateClicked(center)) },
            modifier = modifier,
            cornerRadius = cornerRadius,
            content = content,
        )
    }

    Box(modifier.fillMaxSize()) {
        FrostedBackground()
        Column(
            modifier = Modifier
                .fillMaxSize()
                .safeDrawingPadding()
                .verticalScroll(rememberScrollState())
                .padding(24.dp),
            verticalArrangement = Arrangement.spacedBy(24.dp, Alignment.CenterVertically),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Plate(Modifier.fillMaxWidth().height(160.dp), 32.dp) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    EtchedText("Quick Tra", 52.sp, weight = FontWeight.Black)
                    EtchedText("etched in glass", 16.sp)
                }
            }

            // Boxes
            Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                Plate(Modifier.weight(1f).height(120.dp), 24.dp) {
                    EtchedIcon(Screen1Icons.Heart, 72.dp, contentDescription = "Heart")
                }
                Plate(Modifier.weight(1f).height(120.dp), 120.dp) { EtchedText("72°", 48.sp) }
            }

            // Pills
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Plate(Modifier.weight(1f).height(44.dp)) { EtchedText("Play", 17.sp) }
                Plate(Modifier.weight(1f).height(44.dp)) { EtchedText("Skip", 17.sp) }
                Plate(Modifier.weight(1f).height(44.dp)) { EtchedText("Save", 17.sp) }
            }

            // Circles
            Row(
                horizontalArrangement = Arrangement.spacedBy(16.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Plate(Modifier.size(96.dp)) {
                    EtchedIcon(Screen1Icons.Star, 56.dp, contentDescription = "Star")
                }
                Plate(Modifier.size(72.dp)) {
                    EtchedIcon(Screen1Icons.Play, 44.dp, contentDescription = "Play")
                }
                Plate(Modifier.size(56.dp)) {
                    EtchedIcon(Screen1Icons.Home, 30.dp, contentDescription = "Home")
                }
                Plate(Modifier.size(40.dp)) {
                    EtchedIcon(Screen1Icons.Add, 22.dp, contentDescription = "Add")
                }
            }

            Plate(Modifier.fillMaxWidth().height(72.dp), 20.dp) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    EtchedIcon(Screen1Icons.Bolt, 32.dp)
                    EtchedText("Tap a plate", 22.sp)
                }
            }

            Plate(Modifier.size(200.dp, 64.dp)) { EtchedText("Continue", 26.sp) }
        }
    }
}

@Preview
@Composable
private fun Screen1ContentPreview() {
    GlassScene(rememberLightState()) {
        Screen1Content(state = Screen1State(), onAction = {})
    }
}
