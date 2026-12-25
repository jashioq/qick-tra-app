package com.jan.quicktra.ui.language

import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.text.intl.Locale
import com.jan.quicktra.domain.model.Language

// Static, so that a change composes everything inside again. `stringResource` looks up the language
// each time it is composed, but is not told when that changes.
private val LocalAppLanguage = staticCompositionLocalOf { Language.English }

/**
 * Puts all string resources in [content] into this [language]. When it changes, only the texts do:
 * screens stay open and scrolled as they are.
 */
@Composable
fun AppLanguage(language: Language, content: @Composable () -> Unit) {
    // Before the content, which reads it. Left alone if it is right already: then the app goes on
    // following the phone.
    remember(language) {
        if (Language.forPhone(Locale.current.language) != language) setAppLocale(language.code)
    }
    CompositionLocalProvider(LocalAppLanguage provides language, content = content)
}

/** Sets the language that [Locale.current] has within this app, instead of that of the phone. */
internal expect fun setAppLocale(languageCode: String)
