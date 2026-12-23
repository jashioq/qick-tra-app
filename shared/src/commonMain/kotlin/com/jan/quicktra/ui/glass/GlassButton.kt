package com.jan.quicktra.ui.glass

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.onPlaced
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.Dp

/**
 * A [glassPlate] that can be clicked, with [content] in its center.
 *
 * @param onClick gets the center of the button as a fraction of the scene, which is what
 * [LightState.target] takes.
 */
@Composable
fun GlassButton(
    onClick: (center: Offset) -> Unit,
    modifier: Modifier = Modifier,
    cornerRadius: Dp = Dp.Infinity,
    style: GlassPlateStyle = GlassPlateStyle(),
    content: @Composable BoxScope.() -> Unit,
) {
    val scene = LocalGlassScene.current
    // Only read by the click, which asks it for the position at that moment, scrolled or not.
    val placed = remember { object { var coordinates: LayoutCoordinates? = null } }
    Box(
        modifier = modifier
            .onPlaced { placed.coordinates = it }
            .glassPlate(cornerRadius, style)
            .clickable(interactionSource = null, indication = null, role = Role.Button) {
                placed.coordinates?.let { onClick(scene.centerOf(it)) }
            },
        contentAlignment = Alignment.Center,
        content = content,
    )
}
