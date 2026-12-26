package com.jan.quicktra.presentation.onboarding

import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp

// The text of the onboarding and of the update screen, which is neither etched nor on a plate.

/** Not in sp: it is large already. */
internal fun headlineSize(isLow: Boolean): Dp = if (isLow) 36.dp else 50.dp

internal fun headlineStyle(fontSize: TextUnit) = TextStyle(
    color = Color.White,
    fontSize = fontSize,
    fontWeight = FontWeight.ExtraBold,
    letterSpacing = (-0.02f).em,
    lineHeight = fontSize * 1.02f,
)

/** Looks like the [Headline], but nothing about it moves. */
@Composable
internal fun PlainHeadline(text: String, modifier: Modifier = Modifier) {
    val window = LocalWindowInfo.current.containerSize
    val size = with(LocalDensity.current) { headlineSize(isLow = window.width > window.height).toSp() }
    Text(text = text, modifier = modifier.semantics { heading() }, style = headlineStyle(size))
}

@Composable
internal fun PlainText(text: String) =
    Text(text = text, color = Color.White, fontSize = 20.sp, fontWeight = FontWeight.SemiBold)
