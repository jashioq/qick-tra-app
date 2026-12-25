package com.jan.quicktra.presentation.main.words

sealed interface WordsAction {
    data class QueryChanged(val value: String) : WordsAction

    /** The input has the focus exactly while the keyboard is open. */
    data class InputFocusChanged(val isFocused: Boolean) : WordsAction

    data class WordClicked(val word: String) : WordsAction
}
