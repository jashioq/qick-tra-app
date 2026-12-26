package com.jan.quicktra.presentation.main

import androidx.compose.foundation.lazy.items
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.text.intl.Locale
import androidx.compose.ui.unit.sp
import com.jan.quicktra.domain.model.Language
import com.jan.quicktra.ui.glass.GlassListSheet
import com.jan.quicktra.ui.language.compareInLanguage
import org.jetbrains.compose.resources.stringResource

/** Leaves enough of the screen free to see what it is chosen for. */
private const val MAX_HEIGHT = 0.75f

/**
 * All languages that can be translated into, in alphabetical order.
 *
 * @param error stands above them.
 */
@Composable
internal fun LanguageSheet(
    isOpen: Boolean,
    selected: Language?,
    onLanguageClick: (Language) -> Unit,
    onDismiss: () -> Unit,
    error: String? = null,
) {
    val languages = languagesByName()
    GlassListSheet(isOpen, onDismiss, MAX_HEIGHT) {
        if (error != null) item { DetailsPlate(error, fontSize = 18.sp) }
        items(languages, key = { (language, _) -> language.code }) { (language, name) ->
            LanguagePlate(name, onClick = { onLanguageClick(language) }, isSelected = language == selected)
        }
    }
}

/** With their names. The order depends on the language that the app is in. */
@Composable
private fun languagesByName(): List<Pair<Language, String>> {
    val named = Language.entries.map { it to stringResource(it.nameInAppLanguage) }
    val appLanguage = Locale.current.language
    return remember(named, appLanguage) {
        named.sortedWith { (_, a), (_, b) -> compareInLanguage(a, b, appLanguage) }
    }
}
