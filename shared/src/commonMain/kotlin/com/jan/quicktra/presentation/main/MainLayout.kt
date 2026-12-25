package com.jan.quicktra.presentation.main

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.calculateEndPadding
import androidx.compose.foundation.layout.calculateStartPadding
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import com.jan.quicktra.ui.glass.EtchStyle
import com.jan.quicktra.ui.glass.EtchedIcon
import com.jan.quicktra.ui.glass.EtchedText
import com.jan.quicktra.ui.glass.GlassButton
import com.jan.quicktra.ui.glass.GlassIcons
import com.jan.quicktra.ui.glass.glassPlate
import org.jetbrains.compose.resources.stringResource
import quicktra.shared.generated.resources.Res
import quicktra.shared.generated.resources.details_back

// Shared by all main screens, so that plates line up while one screen follows the other.

/** Of the bar, the round buttons and a plate with a single line of text. */
internal val BAR_HEIGHT = 56.dp
internal val PLATE_GAP = 12.dp

/** Between the bar or the buttons and the plates below. */
internal val BAR_GAP = 28.dp
internal val SIDE_PADDING = 24.dp
internal val EDGE_PADDING = 16.dp

/** Above and below the text on a plate. */
internal val TEXT_PADDING = 16.dp

/** Of the hint in an input, and of an icon that has nothing to do yet. */
internal const val DIM_GLOW = 0.3f

/** Where the light goes while the keyboard is open, right above the bar. */
internal val LIGHT_ABOVE_BAR = Offset(0.5f, 0f)

/** Where it stays while details are shown. */
internal val LIGHT_IN_CENTER = Offset(0.5f, 0.5f)

private val DETAILS_ICON_SIZE = 30.dp

// Like what is typed into the bar.
private val GLOWING = EtchStyle(emission = 1f)

/**
 * Around a list over the whole screen, whose items bring the gap below them. The insets are part of
 * its content, so it can be seen under the system bars while it scrolls.
 */
@Composable
internal fun listPadding(): PaddingValues {
    val insets = WindowInsets.safeDrawing.asPaddingValues()
    val direction = LocalLayoutDirection.current
    return PaddingValues(
        start = insets.calculateStartPadding(direction) + SIDE_PADDING,
        top = insets.calculateTopPadding() + EDGE_PADDING,
        end = insets.calculateEndPadding(direction) + SIDE_PADDING,
        // The last item brings a gap of its own.
        bottom = insets.calculateBottomPadding() + EDGE_PADDING - PLATE_GAP,
    )
}

/**
 * Details of something: [plates] that scroll, and a button to go back above them.
 *
 * @param buttons more buttons, at the other end.
 */
@Composable
internal fun DetailsLayout(
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    buttons: @Composable RowScope.() -> Unit = {},
    plates: @Composable ColumnScope.() -> Unit,
) {
    Box(modifier.fillMaxSize()) {
        // The insets are inside the scrolling part, so it can be seen under the system bars.
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(horizontal = SIDE_PADDING, vertical = EDGE_PADDING)
                .padding(top = BAR_HEIGHT + BAR_GAP),
            verticalArrangement = Arrangement.spacedBy(PLATE_GAP),
            content = plates,
        )
        // Stay in place, above the plates that scroll under them.
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(horizontal = SIDE_PADDING, vertical = EDGE_PADDING),
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            DetailsButton(GlassIcons.Back, stringResource(Res.string.details_back), onBack)
            buttons()
        }
    }
}

@Composable
internal fun DetailsButton(icon: ImageVector, contentDescription: String, onClick: () -> Unit) {
    GlassButton(onClick = { onClick() }, modifier = Modifier.size(BAR_HEIGHT)) {
        EtchedIcon(icon, size = DETAILS_ICON_SIZE, contentDescription = contentDescription)
    }
}

/** Nothing at all if there is no [text]: the service may leave parts of its answer empty. */
@Composable
internal fun DetailsPlate(text: String, fontSize: TextUnit) {
    if (text.isBlank()) return
    EtchedText(
        text = text,
        fontSize = fontSize,
        modifier = Modifier
            .fillMaxWidth()
            .glassPlate(cornerRadius = BAR_HEIGHT / 2)
            .padding(horizontal = SIDE_PADDING, vertical = TEXT_PADDING),
        style = GLOWING,
    )
}
