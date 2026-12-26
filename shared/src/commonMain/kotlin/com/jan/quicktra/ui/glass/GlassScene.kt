package com.jan.quicktra.ui.glass

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.geometry.center
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.onPlaced
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.toSize

/** The frosted sheet that the light shines through. */
@Immutable
data class Frost(
    /** Color of the sheet where no light reaches it. */
    val color: Color = Color(0xFF0B0D12),
    /** Size of one grain. The default is finer than a pixel, which gives the finest frost. */
    val grainSize: Dp = 0.1.dp,
    /** How visible the grain is. 0 turns the frost off, 0.2 is very rough. */
    val grainStrength: Float = 0.1f,
)

/** What everything in a [GlassScene] shares. */
@Stable
class GlassSceneState internal constructor(
    light: LightState,
    frost: Frost,
    internal val sheet: GlassSheetState,
    isLit: Boolean = true,
) {
    /**
     * False while the scene is still dark. True from the first moment that it comes up out of it, so that an
     * animation that waits for it is seen from its start, and nothing is ever seen standing still.
     */
    var isVisible by mutableStateOf(isLit)
        internal set

    /** Whether it is all the way up. */
    internal var isLit by mutableStateOf(isLit)

    var light by mutableStateOf(light)
        internal set
    var frost by mutableStateOf(frost)
        internal set

    /** One for each [TiltingLightEffect] that is there now. */
    internal val tilts = mutableStateListOf<LightTilt>()

    internal var isTouched by mutableStateOf(false)

    /** How many touches have just ended or keys were typed, see [respond]. What they set off goes on. */
    internal var recentTouches by mutableIntStateOf(0)

    /** Then every frame counts: what a touch sets off has to follow it at once. */
    internal val isResponding by derivedStateOf { isTouched || recentTouches > 0 }

    /** How many things ask for a high frame rate, see [LivelyEffect]. */
    internal var liveliness by mutableIntStateOf(0)

    /** False while nothing happens but the light going around. Then fewer frames are enough. */
    internal val isLively by derivedStateOf {
        isResponding || liveliness > 0 || this.light.isLoading || this.light.isGliding
    }

    internal var size by mutableStateOf(Size.Zero)
        private set
    private var coordinates: LayoutCoordinates? = null

    internal fun onPlaced(coordinates: LayoutCoordinates) {
        this.coordinates = coordinates
        size = coordinates.size.toSize()
    }

    /** Top left corner of [child] within the scene, in pixels. */
    internal fun positionOf(child: LayoutCoordinates): Offset =
        coordinates?.takeIf { it.isAttached }?.localPositionOf(child, Offset.Zero) ?: Offset.Zero

    /** Center of [child] as a fraction of the scene, which is what [LightState.position] takes. */
    fun centerOf(child: LayoutCoordinates): Offset {
        val center = positionOf(child) + child.size.toSize().center
        return Offset(center.x / size.width, center.y / size.height)
    }
}

/** The nearest [GlassScene]. A screen can control the light with `LocalGlassScene.current.light`. */
val LocalGlassScene = staticCompositionLocalOf<GlassSceneState> {
    error("FrostedBackground and glassPlate only work inside GlassScene")
}

/**
 * One light shared by everything inside: every [FrostedBackground] shows it and every [glassPlate]
 * reacts to it. It draws nothing itself. Put it around the navigation to keep the same light across
 * screens.
 *
 * It is also where a [GlassBottomSheet] opens, over everything else.
 *
 * @param lightsUp starts as the bare sheet, and brings up the light and everything else once the app is
 * ready. For the start of the app.
 */
@Composable
fun GlassScene(
    light: LightState,
    modifier: Modifier = Modifier,
    frost: Frost = Frost(),
    lightsUp: Boolean = false,
    content: @Composable BoxScope.() -> Unit,
) {
    val coroutineScope = rememberCoroutineScope()
    val scene = remember { GlassSceneState(light, frost, GlassSheetState(coroutineScope), isLit = !lightsUp) }
    scene.light = light
    scene.frost = frost

    CompositionLocalProvider(LocalGlassScene provides scene) {
        Box(
            modifier = modifier.fillMaxSize().sceneFrameRate(scene).onPlaced(scene::onPlaced),
        ) {
            CompositionLocalProvider(LocalGlassSurface provides scene.sheet.surfaceBelow) {
                Box(Modifier.fillMaxSize().recedingUnder(scene.sheet), content = content)
            }
            GlassSheetHost(scene.sheet)
            TiltedLight(scene)
            LightingUp(scene)
        }
    }
}
