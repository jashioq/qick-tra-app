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
import androidx.compose.foundation.layout.heightIn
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
import androidx.compose.ui.unit.sp
import com.jan.quicktra.navigation.swipeToGoBack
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

/** Of a name in a plate as high as the bar, such as that of a setting. */
internal val BAR_FONT_SIZE = 20.sp

/** To both sides of it, like that of the text in the search bar. */
internal val BAR_TEXT_PADDING = 22.dp

/** Where the light goes while the keyboard is open, right above the bar. */
internal val LIGHT_ABOVE_BAR = Offset(0.5f, 0f)

/** Where it stays while details are shown, and during most of the onboarding. */
internal val LIGHT_IN_CENTER = Offset(0.5f, 0.5f)

private val DETAILS_ICON_SIZE = 30.dp

/**
 * Around a list over a whole page of the home screen, whose items bring the gap below them. The insets are part of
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
        // Everything can be scrolled out from under the dots. The last item brings a gap of its own.
        bottom = maxOf(insets.calculateBottomPadding(), pageDotsBottom() + PAGE_DOTS_HEIGHT) + EDGE_PADDING - PLATE_GAP,
    )
}

/**
 * Details of something: [plates] that scroll, and a button to go back above them. A swipe to the right
 * goes back too.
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
    Box(modifier.fillMaxSize().swipeToGoBack()) {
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
        style = EtchStyle(glows = true),
    )
}

/** One of the answers next to each other at the end of a sheet that asks something. */
@Composable
internal fun RowScope.ConfirmationButton(text: String, onClick: () -> Unit) {
    GlassButton(onClick = { onClick() }, modifier = Modifier.weight(1f).heightIn(min = BAR_HEIGHT)) {
        EtchedText(text, BAR_FONT_SIZE, style = EtchStyle(glows = true))
    }
}

/** A button as wide as the screen that glows. */
@Composable
internal fun WideButton(text: String, onClick: () -> Unit) {
    GlassButton(
        onClick = { onClick() },
        modifier = Modifier.fillMaxWidth().heightIn(min = BAR_HEIGHT),
        cornerRadius = BAR_HEIGHT / 2,
    ) {
        EtchedText(text, BAR_FONT_SIZE, style = EtchStyle(glows = true))
    }
}
