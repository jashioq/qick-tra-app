package com.jan.quicktra.presentation.onboarding

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.sp
import com.jan.quicktra.presentation.main.BAR_FONT_SIZE
import com.jan.quicktra.presentation.main.BAR_GAP
import com.jan.quicktra.presentation.main.BAR_HEIGHT
import com.jan.quicktra.presentation.main.EDGE_PADDING
import com.jan.quicktra.presentation.main.PLATE_GAP
import com.jan.quicktra.presentation.main.SIDE_PADDING
import com.jan.quicktra.ui.glass.EtchStyle
import com.jan.quicktra.ui.glass.EtchedText
import com.jan.quicktra.ui.glass.GlassButton

private val TITLE_SIZE = 32.sp

/**
 * A step of the onboarding: a [title] at the top, [content] in the center of the screen, and a button
 * at the bottom that goes on. If the screen is too low for all of it, it scrolls.
 *
 * Unlike in the rest of the app, the text is neither etched nor on a plate: only what can be clicked is
 * made of glass.
 */
@Composable
internal fun OnboardingLayout(
    title: String,
    button: String,
    onButtonClick: () -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit,
) {
    BoxWithConstraints(modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .heightIn(min = maxHeight)
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(horizontal = SIDE_PADDING, vertical = EDGE_PADDING),
            verticalArrangement = Arrangement.SpaceBetween,
        ) {
            // As high as the button, so that what is between them is in the center.
            Box(Modifier.fillMaxWidth().heightIn(min = BAR_HEIGHT), Alignment.Center) {
                OnboardingText(title, TITLE_SIZE, FontWeight.Bold)
            }
            Column(
                modifier = Modifier.padding(vertical = BAR_GAP),
                verticalArrangement = Arrangement.spacedBy(PLATE_GAP),
            ) {
                content()
            }
            GlassButton(
                onClick = { onButtonClick() },
                modifier = Modifier.fillMaxWidth().heightIn(min = BAR_HEIGHT),
                cornerRadius = BAR_HEIGHT / 2,
            ) {
                EtchedText(button, BAR_FONT_SIZE, style = EtchStyle(glows = true))
            }
        }
    }
}

/** Normal text, right on the sheet. */
@Composable
internal fun OnboardingText(text: String, fontSize: TextUnit, weight: FontWeight = FontWeight.Medium) = Text(
    text = text,
    color = Color.White,
    fontSize = fontSize,
    fontWeight = weight,
    textAlign = TextAlign.Center,
    lineHeight = fontSize * 1.2f,
)
