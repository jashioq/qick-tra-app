package com.jan.quicktra.ui.glass

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString

/**
 * [text] up to where someone typing it would be at [progress], from 0 to 1, with the last character
 * just fading in. The rest is transparent but there, so lines break where they will in the end.
 */
internal fun typed(text: String, progress: Float): AnnotatedString {
    if (progress >= 1f) return AnnotatedString(text)
    // A character can be a pair of two chars, which must not be split.
    val starts = text.indices.filterNot { text[it].isLowSurrogate() }
    val typed = progress * starts.size
    return buildAnnotatedString {
        append(text)
        starts.forEachIndexed { index, start ->
            val alpha = (typed - index).coerceIn(0f, 1f)
            val end = starts.getOrElse(index + 1) { text.length }
            if (alpha < 1f) addStyle(SpanStyle(Color.White.copy(alpha = alpha)), start, end)
        }
    }
}
