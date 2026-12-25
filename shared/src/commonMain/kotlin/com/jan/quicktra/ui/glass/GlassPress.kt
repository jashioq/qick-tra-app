package com.jan.quicktra.ui.glass

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.EaseInOut
import androidx.compose.animation.core.EaseOutCubic
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.PressInteraction
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.node.CompositionLocalConsumerModifierNode
import androidx.compose.ui.node.GlobalPositionAwareModifierNode
import androidx.compose.ui.node.ModifierNodeElement
import androidx.compose.ui.node.TraversableNode
import androidx.compose.ui.node.currentValueOf
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.toSize
import androidx.compose.ui.util.lerp
import com.jan.quicktra.ui.glass.shader.PlatformShader
import kotlinx.coroutines.Job
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.launch

private const val LIGHT_UP_MILLIS = 110
private const val SPREAD_MILLIS = 480
private const val FADE_MILLIS = 520

/** For a finger that turns out to scroll. */
private const val CANCEL_MILLIS = 180

private val SINKING = spring<Float>(Spring.DampingRatioNoBouncy, Spring.StiffnessMedium)
private val COMING_BACK = spring<Float>(dampingRatio = 0.5f, stiffness = 420f)

/** How much narrower a pressed plate gets, but never by more than the share. */
private val SINK = 9.dp
private const val MAX_SINK_SHARE = 0.07f

/** How far the light of a pressed plate reaches onto the sheet around it. */
internal val PRESS_SPILL = 14.dp

/** How strong the wave is that runs ahead of the light. */
private const val WAVE = 0.45f

/**
 * What a press does to a plate of glass: it sinks in a little, and light wells up in it under the
 * finger, runs through it to its edges and dies away after the finger is gone.
 *
 * [glassClickable] brings one. The [glassPlate] and everything [etched] inside it find it by themselves.
 */
@Stable
class GlassPress internal constructor() {

    internal val interactions = MutableInteractionSource()

    // Of the component that is pressed, in the scene.
    internal var topLeft by mutableStateOf(Offset.Zero)
    internal var size by mutableStateOf(Size.Zero)

    private var finger by mutableStateOf(Offset.Zero)
    private val light = Animatable(0f)
    private val spread = Animatable(0f)
    private val depth = Animatable(0f)

    /** How bright it is, from 0 to 1. */
    internal val glow: Float get() = light.value

    /** How big the pressed component is compared with its usual size. */
    internal fun scale(density: Density): Float {
        if (size.width <= 0f) return 1f
        return 1f - depth.value * minOf(MAX_SINK_SHARE, with(density) { SINK.toPx() } / size.width)
    }

    /** Animates it whenever it is pressed. Never returns. */
    internal suspend fun follow() = coroutineScope {
        listOf(light, spread, depth).forEach { it.snapTo(0f) }
        var lighting: Job? = null
        var fading: Job? = null

        fun fade(millis: Int) {
            val isLighting = lighting
            fading = launch {
                launch { depth.animateTo(0f, COMING_BACK) }
                // Even the shortest tap lights it up all the way.
                isLighting?.join()
                light.animateTo(0f, tween(millis, easing = EaseInOut))
            }
        }

        interactions.interactions.collect { interaction ->
            when (interaction) {
                is PressInteraction.Press -> {
                    fading?.cancel()
                    finger = interaction.pressPosition
                    launch {
                        spread.snapTo(0f)
                        spread.animateTo(1f, tween(SPREAD_MILLIS, easing = EaseOutCubic))
                    }
                    launch { depth.animateTo(1f, SINKING) }
                    lighting = launch { light.animateTo(1f, tween(LIGHT_UP_MILLIS)) }
                }

                is PressInteraction.Release -> fade(FADE_MILLIS)
                is PressInteraction.Cancel -> fade(CANCEL_MILLIS)
            }
        }
    }

    internal fun setUniforms(shader: PlatformShader) {
        val spread = spread.value
        val position = topLeft + finger
        shader.setUniform("touch", position.x, position.y)
        // The same light has more and more glass to fill.
        shader.setUniform("touchGlow", glow * lerp(1f, 0.75f, spread))
        shader.setUniform("touchReach", lerp(size.minDimension * 0.4f, size.maxDimension * 1.3f, spread))
        shader.setUniform("touchWave", WAVE * (1f - spread))
    }
}

/** For a plate that is not in the [glassClickable] itself, such as [meltingPlates]. */
@Composable
fun rememberGlassPress(): GlassPress = remember { GlassPress() }

/** Sets what `TOUCH_SOURCE` needs. Without a [press], nothing is lit. */
internal fun PlatformShader.setPress(press: GlassPress?) {
    if (press != null && press.glow > 0f) return press.setUniforms(this)
    setUniform("touch", 0f, 0f)
    setUniform("touchGlow", 0f)
    setUniform("touchReach", 1f)
    setUniform("touchWave", 0f)
}

internal data class GlassPressElement(val press: GlassPress) : ModifierNodeElement<GlassPressNode>() {
    override fun create() = GlassPressNode(press)

    // Remembered for as long as the component is there.
    override fun update(node: GlassPressNode) = Unit
}

/** Runs the [press], and lets everything inside find it. */
internal class GlassPressNode(val press: GlassPress) :
    Modifier.Node(),
    TraversableNode,
    GlobalPositionAwareModifierNode,
    CompositionLocalConsumerModifierNode {

    override val traverseKey: Any get() = GlassPressNode::class

    override fun onAttach() {
        coroutineScope.launch { press.follow() }
    }

    override fun onGloballyPositioned(coordinates: LayoutCoordinates) {
        press.topLeft = currentValueOf(LocalGlassScene).positionOf(coordinates)
        press.size = coordinates.size.toSize()
    }
}
