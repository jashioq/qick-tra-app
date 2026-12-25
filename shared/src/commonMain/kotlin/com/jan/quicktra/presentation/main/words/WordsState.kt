package com.jan.quicktra.presentation.main.words

import com.jan.quicktra.domain.model.TranslatedWord

data class WordsState(
    val query: String = "",
    val isInputFocused: Boolean = false,
    /** What matches the [query], best first. Without one, all words, newest first. */
    val words: List<TranslatedWord> = emptyList(),
)
