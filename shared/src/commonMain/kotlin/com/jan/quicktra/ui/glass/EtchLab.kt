package com.jan.quicktra.ui.glass

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/** PROTOTYPE. The style everything etched uses, so that the [EtchLabPanel] can change it live. */
object EtchLab {
    var style by mutableStateOf(EtchStyle.Engraved)

    /** False leaves the plates empty. */
    var visible by mutableStateOf(true)
}

/** PROTOTYPE. Presets and sliders for [EtchLab]. Sits outside the scene, so it doesn't move the light. */
@Composable
fun EtchLabPanel(modifier: Modifier = Modifier) {
    var open by remember { mutableStateOf(false) }
    val style = EtchLab.style
    val shape = RoundedCornerShape(20.dp)

    if (!open) {
        Text(
            text = "Tune",
            modifier = modifier
                .safeDrawingPadding()
                .padding(8.dp)
                .background(Color.Black.copy(alpha = 0.5f), shape)
                .clickable { open = true }
                .padding(horizontal = 16.dp, vertical = 8.dp),
            fontSize = 13.sp,
        )
        return
    }

    @Composable
    fun Tuner(name: String, value: Float, max: Float, onChange: (Float) -> Unit) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(name, Modifier.width(68.dp), fontSize = 13.sp)
            Slider(value, onChange, Modifier.weight(1f).height(26.dp), valueRange = 0f..max)
            Text(
                text = ((value * 100).toInt() / 100f).toString(),
                modifier = Modifier.padding(start = 8.dp).width(36.dp),
                fontSize = 13.sp,
            )
        }
    }

    Column(
        modifier
            .safeDrawingPadding()
            .padding(8.dp)
            .fillMaxWidth()
            .background(Color.Black.copy(alpha = 0.75f), shape)
            // Swallows touches between the sliders.
            .clickable(interactionSource = null, indication = null) {}
            .padding(16.dp),
    ) {
        Row(
            Modifier
                .fillMaxWidth()
                .toggleable(EtchLab.visible, role = Role.Switch) { EtchLab.visible = it }
                .padding(4.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text("Etching", fontSize = 13.sp)
            Switch(EtchLab.visible, onCheckedChange = null)
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            @Composable
            fun Choice(name: String, onClick: () -> Unit) =
                Text(name, Modifier.clickable(onClick = onClick).padding(4.dp), fontSize = 13.sp)

            Choice("Sandblast") { EtchLab.style = EtchStyle.Sandblasted }
            Choice("Engraved") { EtchLab.style = EtchStyle.Engraved }
            Choice("Carved") { EtchLab.style = EtchStyle.Carved }
            Choice("Edge-lit") { EtchLab.style = EtchStyle.EdgeLit }
            Choice("Close") { open = false }
        }
        // In percent of the size.
        Tuner("Soft", style.softness * 100f, 10f) { EtchLab.style = style.copy(softness = it / 100f) }
        Tuner("Depth", style.depth, 2f) { EtchLab.style = style.copy(depth = it) }
        Tuner("Frost", style.frost, 1f) { EtchLab.style = style.copy(frost = it) }
        Tuner("Shine", style.shine, 2f) { EtchLab.style = style.copy(shine = it) }
        Tuner("Halo", style.glow, 2f) { EtchLab.style = style.copy(glow = it) }
        Tuner("Pale", style.pale, 1f) { EtchLab.style = style.copy(pale = it) }
        Tuner("Texture", style.texture, 1.5f) { EtchLab.style = style.copy(texture = it) }
        Tuner("Thickness", style.thickness, 1.5f) { EtchLab.style = style.copy(thickness = it) }
    }
}
