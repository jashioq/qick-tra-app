package com.jan.quicktra.presentation.main.worddetails

import com.jan.quicktra.domain.model.TranslatedWord

data class WordDetailsState(
    /** Null until it has been read. */
    val word: TranslatedWord? = null,
)
