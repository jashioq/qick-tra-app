package com.jan.quicktra.ui.language

import java.text.Collator
import java.util.Locale

internal actual fun compareInLanguage(a: String, b: String, languageCode: String): Int =
    Collator.getInstance(Locale.forLanguageTag(languageCode)).compare(a, b)
