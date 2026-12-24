package com.jan.quicktra.presentation.main.screen1

sealed interface Screen1Action {
    data class TextChanged(val value: String) : Screen1Action

    data object TranslateClicked : Screen1Action

    /** The new translation has been fully revealed. */
    data object NewTranslationShown : Screen1Action
}
