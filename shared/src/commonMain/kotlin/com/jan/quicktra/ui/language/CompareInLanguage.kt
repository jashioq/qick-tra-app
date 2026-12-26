package com.jan.quicktra.ui.language

/** The alphabetical order of a language: in Polish, Ł comes right after L, and not after Z. */
internal expect fun compareInLanguage(a: String, b: String, languageCode: String): Int
