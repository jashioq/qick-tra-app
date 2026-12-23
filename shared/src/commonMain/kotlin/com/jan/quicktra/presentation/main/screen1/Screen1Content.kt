package com.jan.quicktra.presentation.main.screen1

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.onPlaced
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.jan.quicktra.ui.glass.EtchIcons
import com.jan.quicktra.ui.glass.EtchedIcon
import com.jan.quicktra.ui.glass.EtchedText
import com.jan.quicktra.ui.glass.FrostedBackground
import com.jan.quicktra.ui.glass.GlassScene
import com.jan.quicktra.ui.glass.LocalGlassScene
import com.jan.quicktra.ui.glass.glassPlate
import com.jan.quicktra.ui.glass.rememberLightState

/** A showcase of glass shapes with something etched into them, on the frosted background. Each one can be clicked. */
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
        content: @Composable () -> Unit,
    ) {
        ClickablePlate(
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
                Plate(Modifier.weight(1f).height(120.dp), 24.dp) { EtchedIcon(EtchIcons.Heart, 72.dp) }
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
                Plate(Modifier.size(96.dp)) { EtchedIcon(EtchIcons.Star, 56.dp) }
                Plate(Modifier.size(72.dp)) { EtchedIcon(EtchIcons.Play, 44.dp) }
                Plate(Modifier.size(56.dp)) { EtchedIcon(EtchIcons.Home, 30.dp) }
                Plate(Modifier.size(40.dp)) { EtchedIcon(EtchIcons.Add, 22.dp) }
            }

            Plate(Modifier.fillMaxWidth().height(72.dp), 20.dp) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    EtchedIcon(EtchIcons.Bolt, 32.dp)
                    EtchedText("Tap a plate", 22.sp)
                }
            }

            Plate(Modifier.size(200.dp, 64.dp)) { EtchedText("Continue", 26.sp) }
        }
    }
}

/** A glass button. [onClick] gets its center, as a fraction of the glass scene. */
@Composable
private fun ClickablePlate(
    onClick: (center: Offset) -> Unit,
    modifier: Modifier,
    cornerRadius: Dp,
    content: @Composable () -> Unit,
) {
    val scene = LocalGlassScene.current
    // Only read by the click, which asks it for the position at that moment, scrolled or not.
    val placed = remember { object { var coordinates: LayoutCoordinates? = null } }
    Box(
        modifier
            .onPlaced { placed.coordinates = it }
            .glassPlate(cornerRadius)
            .clickable(interactionSource = null, indication = null, role = Role.Button) {
                placed.coordinates?.let { onClick(scene.centerOf(it)) }
            },
        contentAlignment = Alignment.Center,
    ) { content() }
}

@Preview
@Composable
private fun Screen1ContentPreview() {
    GlassScene(rememberLightState()) {
        Screen1Content(state = Screen1State(), onAction = {})
    }
}
